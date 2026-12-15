package io.github.profetgit.snappyblocks.burst;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.snappyblocks.Clock;
import io.github.profetgit.snappyblocks.Compat;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.Probe;
import io.github.profetgit.snappyblocks.RenderPass;
import io.github.profetgit.snappyblocks.Rtt;
import io.github.profetgit.snappyblocks.Tune;
import io.github.profetgit.snappyblocks.item.ItemPose;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.joml.Quaternionf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import io.github.profetgit.snappyblocks.pop.PopRenderState;
import io.github.profetgit.snappyblocks.pop.Pops;
import io.github.profetgit.snappyblocks.pulse.Pulses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Util;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Break burst (PRD §5.3, M1 core). A break is level event 2001 together with the spot turning to air or fluid within a
 * tick, in either order. The block holds for a beat with a short squash (the hit-stop), then shrinks away about its
 * centre while chunky chips cut from its own texture spray out (the user's pick 2026-10-29, after rejecting mini copies
 * of the block: "spawns many times the same block just smaller"). {@link Break} has the other animations the player can
 * pick instead. Item entities that spawn at its centre right after (the drops, one round trip later on a server) are
 * claimed: hidden until the burst opens, then drawn springing out of the centre to where they really are.
 */
public final class Bursts {
    static final String HOLD = Tune.def("burst.hold", 1);
    /** Squash at the end of the hold: height shrinks by this share, width grows by half of it. */
    static final String SQUASH = Tune.def("burst.squash", 0.12);
    static final String SHRINK = Tune.def("burst.shrink", 4);
    static final String CHIPS = Tune.def("burst.bits", 12);
    static final String CHIP_SIZE = Tune.def("burst.chipSize", 2.2);
    static final String CHIP_SPEED = Tune.def("burst.chipSpeed", 1.6);
    static final String DROP_SPRING = Tune.def("drop.spring", 6);
    /**
     * Watchdog (PRD pillar 4): a claimed drop is shown after this many ticks whatever happens, and at once while the
     * clock stands still. Ticks, not wall time, so an offline render (a Flashback export) keeps its drops in the burst.
     */
    static final long HIDE_LIMIT_TICKS = 6;
    /** Bursts per tick across the world (PRD §5.3 budget): full ones, then lite ones (no chips), then vanilla only. */
    static final int FULL_BUDGET = 8, LITE_BUDGET = 32;
    /** Full effect within this distance, lite to {@link #RANGE}, nothing beyond. */
    static final double FULL_RANGE = 32, RANGE = 64;
    /** A denied placement's copy shrinks out over this many ticks (PRD §5.1). */
    static final double FADE_TICKS = 3;
    /**
     * Chips made per frame at most. With many mods installed a chip costs ~55 µs to make (measured 2026-10-31 in the
     * user's 42-mod profile: 80 chips, 4.4 ms in one frame), so a mass break's chips spread over a few frames.
     */
    static final int CHIPS_PER_FRAME = 16;
    /** A burst chip lasts this many ticks, plus up to the spread. */
    public static final int LIFE = 18, LIFE_SPREAD = 12;
    private static int frameChips;
    /** Several drops leave the burst one after another, this many ticks apart (the fan). */
    static final double FAN_STEP = 0.5;

    static final class Burst {
        // the Sable sub-level holding the block, or null
        Object sub;
        final BlockPos pos;
        final BlockState state;
        /** The face the block was mined from, null for a break in one hit. */
        Direction face;
        /** When the burst's timeline starts: once the chunk mesh without the block is live (see {@link #live}). */
        double t0;
        final double born;
        /** Util.getNanos() at the break: a mesh compiled after this no longer has the block. */
        final long breakNs = Util.getNanos();
        final long breakWallNs = System.nanoTime();
        /**
         * The chunk mesh still shows the broken block for a frame or more after the break; drawing the squash over it
         * shows both. The timeline waits until a mesh compiled after the break is live (the place pop's hand-off rule),
         * or {@link #MESH_LIMIT_NS}.
         */
        boolean live;
        final double cx, cy, cz;
        /** The block as it stood, lit by the real level around it (same look as the terrain block it replaces). */
        final PopRenderState whole = new PopRenderState();
        boolean chipped;
        int first = -1;
        /** No chips (the budget's lite tier, or a fade). */
        boolean lite;
        /** The block model is empty (a chest: all block-entity renderer): nothing to shrink, no hold. */
        boolean bare;
        /** The break animation, as the config had it when the block broke. */
        Break.Style style = Break.Style.BURST;
        /** A full block stands beside the spot. */
        boolean tight;
        /** A denied placement shrinking out from {@code from} about a pivot: no hold, no squash, no claims. */
        boolean fade;
        /** A new block took the spot: the animation isn't drawn through it. */
        boolean covered;
        double from = 1;
        float px = 0.5f, py = 0.5f, pz = 0.5f;
        final double claimUntil;
        int claims;

        Burst(BlockPos pos, BlockState state, double t0, double claimUntil) {
            this.pos = pos;
            this.state = state;
            this.t0 = t0;
            this.born = t0;
            this.cx = pos.getX() + 0.5;
            this.cy = pos.getY() + 0.5;
            this.cz = pos.getZ() + 0.5;
            this.claimUntil = claimUntil;
        }
    }

    /** A claimed drop: hidden until {@code revealAt}, then sprung from the burst centre. */
    static final class Claim {
        final double ox, oy, oz;
        final Burst burst;
        /** Ticks after the burst's timeline starts. */
        final double revealAfter;
        /** Lift of the arc out of the burst, for one of several drops. */
        double arc;
        final long hiddenTick = Clock.ticks();
        double shownAt = Double.NaN;

        Claim(Burst burst, double revealAfter) {
            this.burst = burst;
            this.ox = burst.cx;
            this.oy = burst.cy;
            this.oz = burst.cz;
            this.revealAfter = revealAfter;
        }
    }

    private static final List<Burst> BURSTS = new ArrayList<>();
    private static final Long2ObjectOpenHashMap<double[]> EVENTS = new Long2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap<Object[]> REMOVED = new Long2ObjectOpenHashMap<>();
    private static final Int2ObjectOpenHashMap<Claim> CLAIMS = new Int2ObjectOpenHashMap<>();
    /** Items that arrived in the last ticks: a server sends a break's drops before its block update. */
    private static final List<double[]> RECENT = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    /** (sectionNode, compileTaskStartTimeNs) of meshes that went live; filled from mesh threads too. */
    private static final ConcurrentLinkedQueue<long[]> LIVE = new ConcurrentLinkedQueue<>();
    static final long MESH_LIMIT_NS = 150_000_000L;
    /**
     * With a chunk mesher of its own installed and no live signal seen yet (its hook didn't apply, an unknown version),
     * the wait is cut to a few frames: Sodium rebuilds a broken block's section within one to three frames, and a late
     * burst shows as the block blinking out first (GitHub issue 2).
     */
    static final long MESH_LIMIT_BLIND_NS = 45_000_000L;
    private static boolean meshSeen;
    private static long budgetTick = -1;
    private static int budgetUsed;

    public static int started, claimed, revealed, watchdogs, overBudget, lite, fades, denied, meshWaits, stopReveals, covered;
    /** The latest planned reveal of a claimed drop, ticks after its burst starts (test hook; reset by the tests). */
    public static double latestReveal;
    public static Chip.Material lastMaterial;
    /** Chips made by bursts (test hook). */
    public static int chipsMade;
    /** Ticks from a burst's start to the arrival of a drop it claimed: the round trip as the player sees it. */
    public static double maxClaimDelay;
    public static long spentNanos;
    /** The part of spentNanos spent making chips (test hook). */
    public static long chipNanos;

    private Bursts() {}

    public static void clear() {
        Puff.clear();
        BURSTS.clear();
        EVENTS.clear();
        REMOVED.clear();
        CLAIMS.clear();
        RECENT.clear();
    }

    public static int active() {
        return BURSTS.size();
    }

    public static int hiddenDrops() {
        int n = 0;
        for (Claim c : CLAIMS.values()) if (Double.isNaN(c.shownAt)) n++;
        return n;
    }

    /** LevelEventHandler.levelEvent. */
    public static void levelEvent(int type, BlockPos pos, int data) {
        if (type != 2001 || !on()) return;
        long key = pos.asLong();
        Object[] removed = REMOVED.remove(key);
        BlockState state = Block.stateById(data);
        if (removed != null && Clock.ticks() - (long) removed[0] <= 1) {
            start(pos.immutable(), state.isAir() ? (BlockState) removed[1] : state);
        } else {
            EVENTS.put(key, new double[] {Clock.ticks(), data});
        }
    }

    /** Every client block change. */
    public static void blockChanged(BlockPos pos, BlockState old, BlockState now) {
        Pulses.blockChanged(pos);
        if (Probe.syncing && Probe.empty(old) && !Probe.empty(now)) {
            deny(pos, now);
            return;
        }
        // a piston's head moving into the spot it just broke is part of the break
        if (Probe.empty(old) && !Probe.empty(now) && !now.is(Blocks.MOVING_PISTON)) cover(pos);
        if (!on() || Probe.empty(old) || !Probe.empty(now)) return;
        long key = pos.asLong();
        double[] ev = EVENTS.remove(key);
        if (ev != null && Clock.ticks() - (long) ev[0] <= 1) {
            BlockState state = Block.stateById((int) ev[1]);
            start(pos.immutable(), state.isAir() ? old : state);
        } else {
            REMOVED.put(key, new Object[] {Clock.ticks(), old});
        }
    }

    private static void cover(BlockPos pos) {
        for (Burst b : BURSTS) {
            if (b.covered || !b.pos.equals(pos)) continue;
            b.covered = true;
            covered++;
        }
    }

    private static boolean on() {
        return Config.get().enabled && Config.get().burst;
    }

    private static void start(BlockPos pos, BlockState state) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !Pops.drawnLikeModel(state) || Pops.modRenderer(state) || Compat.timberChop(pos)) return;
        if (Compat.harvestSweep && state.is(BlockTags.CROPS)) return;
        // the camera, not the player: in a replay the two can be far apart
        Object sub = Compat.subLevel(level, pos);
        // a sub-level's blocks are stored far from where they show: always near enough
        double d2 = sub != null ? 0 : mc.gameRenderer.mainCamera().position().distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (d2 > RANGE * RANGE) return;
        if (budgetTick != Clock.ticks()) {
            budgetTick = Clock.ticks();
            budgetUsed = 0;
        }
        boolean full = ++budgetUsed <= FULL_BUDGET && d2 <= FULL_RANGE * FULL_RANGE;
        if (!full && budgetUsed > FULL_BUDGET + LITE_BUDGET) {
            overBudget++;
            return;
        }
        double now = Clock.now();
        Burst b = new Burst(pos, state, now, now + Rtt.ticks() + 4);
        b.sub = sub;
        b.face = Pulses.minedFace(pos);
        b.lite = !full;
        b.bare = !Pops.hasQuads(state);
        b.style = Break.style();
        for (Direction d : Direction.Plane.HORIZONTAL) b.tight |= level.getBlockState(pos.relative(d)).canOcclude();

        setup(b.whole, level, pos, state);
        // a block that turns or spreads shows sides its neighbours hid: draw and light it as a loose one
        b.whole.loose = b.style != Break.Style.BURST;
        BURSTS.add(b);
        started++;
        if (b.lite) lite++;
        for (Iterator<double[]> it = RECENT.iterator(); it.hasNext(); ) {
            double[] r = it.next();
            if (tryClaim(b, (int) r[0], r[1], r[2], r[3])) it.remove();
        }
    }

    /** A denied placement (PRD §5.1): the copy, at its current scale, shrinks out about its pivot. */
    public static void fade(BlockPos pos, BlockState state, double from, float px, float py, float pz) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Compat.onSubLevel(level, pos)) return;
        double now = Clock.now();
        Burst b = new Burst(pos, state, now, now);
        b.fade = b.lite = b.chipped = b.live = true;
        b.from = from;
        b.px = px;
        b.py = py;
        b.pz = pz;
        setup(b.whole, level, pos, state);
        BURSTS.add(b);
        fades++;
    }

    /**
     * A denied break (PRD §5.3): the server put the block back while it was bursting. The shrink stops, nothing more is
     * claimed, and the block grows back from where the shrink was.
     */
    private static void deny(BlockPos pos, BlockState now) {
        double t = Clock.now();
        for (Iterator<Burst> it = BURSTS.iterator(); it.hasNext(); ) {
            Burst b = it.next();
            if (b.fade || !b.pos.equals(pos)) continue;
            it.remove();
            denied++;
            Pops.regrow(pos.immutable(), now, b.live ? shape(b, t - b.t0)[2] : 1);
            return;
        }
    }

    private static void setup(PopRenderState r, ClientLevel level, BlockPos pos, BlockState state) {
        r.init(level, pos, state);
    }

    /** ClientPacketListener.handleAddEntity: an item at a fresh burst's centre is its drop. */
    public static void entityAdded(int id, EntityType<?> type, double x, double y, double z) {
        if (type != EntityTypes.ITEM || !Config.get().items) return;
        double now = Clock.now();
        for (Burst b : BURSTS) {
            if (now <= b.claimUntil && tryClaim(b, id, x, y, z)) return;
        }
        RECENT.add(new double[] {id, x, y, z, Clock.ticks()});
    }

    /**
     * Items that spawn inside the broken block's cube are its drops (a block's drops spawn within 0.25 of its centre, a
     * container's contents anywhere in the cube). At most 8 per burst; they leave one after another (the fan), and
     * the rest of a big container's contents stay vanilla.
     */
    private static boolean tryClaim(Burst b, int id, double x, double y, double z) {
        if (b.fade || b.claims >= 8) return false;
        double dx = x - b.cx, dy = y - b.cy, dz = z - b.cz;
        if (Math.abs(dx) > 0.55 || Math.abs(dy) > 0.6 || Math.abs(dz) > 0.55) return false;
        int i = b.claims++;
        maxClaimDelay = Math.max(maxClaimDelay, Clock.now() - b.born);
        double open = Break.revealAfter(b.style, b.bare);
        double after = open + i * FAN_STEP;
        // a slowed break still shows every drop before it can be picked up
        if (Break.speed() < 1) after = Math.min(after, Break.REVEAL_LATEST);
        latestReveal = Math.max(latestReveal, after);
        Claim c = new Claim(b, after);
        if (i > 0) {
            c.arc = 0.35;
            Claim first = CLAIMS.get(b.first);
            if (first != null) first.arc = 0.35;
            lastFanSpread = Math.max(lastFanSpread, i * FAN_STEP);
        } else {
            b.first = id;
        }
        CLAIMS.put(id, c);
        claimed++;
        return true;
    }

    /** The widest fan of one burst so far: ticks between its first and last reveal (test hook). */
    public static double lastFanSpread;

    /** EntityRenderDispatcher.shouldRender: a claimed drop isn't drawn until its burst opens. */
    public static boolean hidden(Entity e) {
        if (CLAIMS.isEmpty()) return false;
        Claim c = CLAIMS.get(e.getId());
        return c != null && Double.isNaN(c.shownAt);
    }

    /** ItemEntityRenderer.extractRenderState: a shown claimed drop springs from the burst centre to its real place. */
    public static void offset(int id, ItemPose state) {
        Claim c = CLAIMS.get(id);
        if (c == null || Double.isNaN(c.shownAt)) return;
        double u = (Clock.now() - c.shownAt) / Math.max(1, Tune.get(DROP_SPRING));
        if (u >= 1) return;
        double k = springBack(u);
        state.x += (c.ox - state.x) * k;
        state.y += (c.oy - state.y) * k + c.arc * 4 * u * (1 - u);
        state.z += (c.oz - state.z) * k;
    }

    /** Ticks after the burst starts at which its first drop shows. */
    public static double revealAfter(boolean bare) {
        return Break.revealAfter(Break.style(), bare);
    }

    /** How much of a spring's start offset is left at {@code u} (0..1): drops from the burst, thrown stacks from the hand. */
    public static double springBack(double u) {
        double k = 1 - Math.min(1, Math.max(0, u));
        return k * k * k;
    }

    /** Ticks a drop takes from the burst centre to its own place. */
    public static double dropSpringTicks() {
        return Math.max(1, Tune.get(DROP_SPRING));
    }

    /** Ticks from the start of a burst until the block is gone. */
    public static double burstTicks() {
        return Break.duration(Break.style(), false);
    }

    /** A section mesh went live (any thread). */
    public static void meshLive(long sectionNode, long compileStartNs) {
        meshSeen = true;
        if (!BURSTS.isEmpty()) LIVE.add(new long[] {sectionNode, compileStartNs});
    }

    /** Render thread, every frame before drawing and every client tick. */
    public static void update() {
        double now = Clock.now();
        long wall = System.nanoTime();
        long[] l;
        while ((l = LIVE.poll()) != null) {
            for (Burst b : BURSTS) {
                if (!b.live && l[1] > b.breakNs && SectionPos.blockToSection(b.pos.asLong()) == l[0]) {
                    b.live = true;
                    b.t0 = now;
                }
            }
        }
        long limit = Compat.meshReplaced && !meshSeen ? MESH_LIMIT_BLIND_NS : MESH_LIMIT_NS;
        for (Burst b : BURSTS) {
            if (!b.live && wall - b.breakWallNs > limit) {
                b.live = true;
                b.t0 = now;
                meshWaits++;
            }
        }
        double spring = Tune.get(DROP_SPRING);
        for (Iterator<Claim> it = CLAIMS.values().iterator(); it.hasNext(); ) {
            Claim c = it.next();
            if (Double.isNaN(c.shownAt)) {
                // the longer animations show their drop later, so their watchdog waits longer too
                long hide = c.burst.style == Break.Style.BURST && Break.speed() >= 1 ? HIDE_LIMIT_TICKS
                    : Math.max(HIDE_LIMIT_TICKS, (long) Math.ceil(c.revealAfter) + 4);
                boolean stopped = Clock.stopped(), late = Clock.ticks() - c.hiddenTick >= hide;
                boolean due = c.burst.live && now >= c.burst.t0 + c.revealAfter;
                if (due || late || stopped) {
                    c.shownAt = now;
                    revealed++;
                    if (!due && stopped) stopReveals++;
                    else if (!due) watchdogs++;
                }
            } else if (now - c.shownAt > spring + 1) {
                it.remove();
            }
        }
        BURSTS.removeIf(b -> b.live && now - b.t0 > (b.fade ? FADE_TICKS : Break.duration(b.style, b.bare) + 1) && now > b.claimUntil);
        long t = Clock.ticks();
        EVENTS.values().removeIf(e -> t - (long) e[0] > 1);
        REMOVED.values().removeIf(r -> t - (long) r[0] > 1);
        RECENT.removeIf(r -> t - (long) r[4] > 2);
    }

    /**
     * Chunky chips cut from the block's texture, outward from the centre. Their flight follows the material (glass
     * flatter and faster, leaves drift, sand and gravel fall sooner, wool soft).
     */
    /** Chips another effect may still make this frame ({@link Puff}), out of the same budget. */
    static int spend(int want) {
        if (frameChips >= CHIPS_PER_FRAME) return 0;
        frameChips += want;
        return want;
    }

    /** End of every frame: a new chip budget. */
    public static void frame() {
        frameChips = 0;
    }

    /** Chips per full burst, after the particles video setting. */
    public static int chipCount() {
        if (!Config.get().chips) return 0;
        int n = (int) Math.round(Tune.get(CHIPS) * Break.strength());
        return switch (Minecraft.getInstance().options.particles().get()) {
            case MINIMAL -> 0;
            case DECREASED -> n / 2;
            default -> n;
        };
    }

    /** The burst chips' base speed (blocks per tick). */
    public static double chipSpeed() {
        return 0.2 * Tune.get(CHIP_SPEED) * Config.get().amplitude() * (0.4 + 0.6 * Break.strength());
    }

    /**
     * A burst mixes a couple of big chunks (the first sixth), medium chips and many small bits (the last half). Even the
     * big ones stay near a quarter block: larger, they read as copies of the block and their pixels swell.
     */
    public static double sizeFactor(int i, int n) {
        return i * 6 < n ? 0.85 : i * 2 < n ? 0.7 : 0.5;
    }

    /** Big chunks are heavy and slow, small bits fly. */
    public static double speedFactor(int i, int n) {
        return i * 6 < n ? 0.75 : i * 2 < n ? 1 : 1.3;
    }

    /**
     * A burst chip's speed before its material: outward from the centre ({@code ox, oy, oz} in -0.5..0.5), up, and
     * out of the face that was mined (null: broken in one hit).
     */
    public static double[] burstSpeed(double ox, double oy, double oz, double speed, Direction face) {
        double x = ox * speed * 2, y = (oy + 0.6) * speed, z = oz * speed * 2;
        if (face != null) {
            x += face.getStepX() * speed * 0.6;
            y += Math.max(0, face.getStepY()) * speed * 0.35;
            z += face.getStepZ() * speed * 0.6;
        }
        return new double[] {x, y, z};
    }

    /** The burst chips' base size factor (each varies from 0.9x to 1.1x, times {@link #sizeFactor}). */
    public static double chipSize() {
        return Tune.get(CHIP_SIZE);
    }

    /** Returns how many chips it made. */
    private static int chips(Burst b) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || b.lite || !b.state.shouldSpawnTerrainParticles()) return 0;
        int n = chipCount();
        Chip.Material m = Chip.Material.of(b.state);
        lastMaterial = m;
        for (int i = 0; i < n; i++) {
            double r = RANDOM.nextDouble(), s = RANDOM.nextDouble(), u = RANDOM.nextDouble();
            float size = (float) (chipSize() * sizeFactor(i, n) * (0.9 + 0.2 * RANDOM.nextDouble()));
            double[] p = Break.launch(b.style, i, n, r, s, u, size, b.face);
            Chip c = new Chip(mc.level, b.cx + p[0], b.pos.getY() + p[1], b.cz + p[2], 0, 0, 0, b.state, b.pos);
            c.sized(size);
            c.fly(m, p[3], p[4], p[5], LIFE + RANDOM.nextInt(LIFE_SPREAD));
            mc.particleEngine.add(c);
        }
        chipsMade += n;
        return n;
    }

    /** The hit-stop before the shrink: none for a bare burst, and none in Calm mode (PRD §5.6). */
    public static double hold(boolean bare) {
        return bare || Config.get().calm ? 0 : Tune.get(HOLD);
    }

    /** A burst's shape at {@code t} ticks ({@link Break#shape}). A fade shrinks from {@code from} only. */
    static double[] shape(Burst b, double t) {
        if (b.fade) {
            double u = Math.min(1, t / FADE_TICKS);
            return new double[] {1, 1, b.from * (1 - u * u), 0, 0};
        }
        return Break.shape(b.style, b.bare, b.tight, t);
    }

    /** The chosen animation's shape at {@code t} ticks, with room round it. */
    public static double[] shape(boolean bare, double t) {
        return Break.shape(Break.style(), bare, false, t);
    }

    /** With the pops, in the transient-block pass. */
    public static void submit(RenderPass pass) {
        long t0 = System.nanoTime();
        try {
            update();
            Puff.update();
//? if >=1.21.2 {
            Dust.submit(pass);
//?}
            if (BURSTS.isEmpty()) return;
            PoseStack ps = pass.ps;
            Vec3 cam = pass.cam;
            double now = Clock.now();
            for (Burst b : BURSTS) {
                if (!b.live) continue;
                double t = now - b.t0;
                if (t >= Break.chipsAt(b.style, b.bare) && !b.chipped && frameChips < CHIPS_PER_FRAME) {
                    b.chipped = true;
                    long c0 = System.nanoTime();
                    frameChips += chips(b);
                    chipNanos += System.nanoTime() - c0;
                }
                if (b.bare || b.covered || t >= (b.fade ? FADE_TICKS : Break.duration(b.style, false))) continue;
                double[] sc = shape(b, t);
                org.joml.Matrix4f base = new org.joml.Matrix4f(ps.last().pose());
                ps.pushPose();
                if (b.fade) {
                    ps.translate(b.pos.getX() - cam.x, b.pos.getY() - cam.y, b.pos.getZ() - cam.z);
                    ps.translate(b.px, b.py, b.pz);
                    ps.scale((float) sc[2], (float) sc[2], (float) sc[2]);
                    ps.translate(-b.px, -b.py, -b.pz);
                } else {
                    Compat.toBlock(b.sub, ps, cam, b.pos);
                    ps.translate(b.cx - b.pos.getX(), sc[4], b.cz - b.pos.getZ());
                    ps.scale((float) sc[0], (float) sc[1], (float) sc[0]);
                    ps.translate(0, 0.5, 0);
                    // rotateAround: the one rotation every version's PoseStack names alike
                    if (sc[3] != 0) ps.rotateAround(new Quaternionf().rotationY((float) sc[3]), 0, 0, 0);
                    ps.scale((float) sc[2], (float) sc[2], (float) sc[2]);
                    ps.translate(-0.5, -0.5, -0.5);
                }
                if (b.fade || b.sub != null || !Looks.draw(pass, base, b.state, b.pos, sc[3])) b.whole.draw(pass);
                ps.popPose();
            }
        } finally {
            spentNanos += System.nanoTime() - t0;
        }
    }
}
