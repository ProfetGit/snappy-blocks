package io.github.profetgit.snappyblocks.pop;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.snappyblocks.Clock;
import io.github.profetgit.snappyblocks.Compat;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.Probe;
import io.github.profetgit.snappyblocks.RenderPass;
import io.github.profetgit.snappyblocks.SnappyBlocks;
import io.github.profetgit.snappyblocks.Tune;
import io.github.profetgit.snappyblocks.burst.Bursts;
import io.github.profetgit.snappyblocks.burst.Puff;
import io.github.profetgit.snappyblocks.pulse.Pulses;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2BooleanOpenHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.joml.Matrix3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=1.21.2 {
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
//?} else {
/*import net.minecraft.client.resources.model.BakedModel;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.HangingRootsBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * Place pop (PRD §5.1). A placed block is left out of the chunk mesh ({@link Hidden}) and drawn instead as a vanilla
 * moving block (the piston and falling-block path) that grows about its support face. When the curve ends the block is
 * meshed again, and the copy stays at full size until a mesh whose compile started after that is live: the rule
 * vanilla's own transient blocks use (LevelRenderer.removeTransientBlocksInSection), so the swap has no gap.
 */
public final class Pops {
    /**
     * Watchdogs (PRD pillar 4). A hidden block is meshed again after this many ticks, or at once while the clock stands
     * still (pause, /tick freeze). Ticks, not wall time: an offline render (a Flashback export) runs the clock slower
     * than real time, and a wall-time limit would cut its pops short. A released copy waiting for its mesh is dropped
     * after a second of wall time (meshing doesn't follow the clock).
     */
    static final long HIDE_LIMIT_TICKS = 20, HANDOFF_LIMIT_NS = 1_000_000_000L;
    /** Live pops at most; further placements stay vanilla (a placing mod at any rate stays cheap). */
    static final int CAP = 64;

    static final class Pop {
        // the Sable sub-level holding the block, or null
        Object sub;
        final BlockPos pos;
        BlockState state;
        final double t0;
        final long startTick = Clock.ticks();
        final float px, py, pz;
        final PopRenderState render = new PopRenderState();
        /** Drawn by its block-entity renderer only: nothing is hidden, the renderer's pose is scaled (no hand-off). */
        boolean entity;
        /** A denied break growing back from {@code from} (PRD §5.3), instead of the place curve. */
        boolean regrow;
        double from;
        /** The placing animation, and how it fits the spot ({@link Place#fit}). */
        Place.Style style = Place.Style.POP;
        Direction support = Direction.DOWN, side = Direction.EAST;
        boolean tight, blocked;
        int anchor;
        /** Util.getNanos() when meshed again (the compile-start clock); 0 while hidden. */
        long releaseNs;
        long releaseWallNs;

        Pop(BlockPos pos, BlockState state, double t0, float px, float py, float pz) {
            this.pos = pos;
            this.state = state;
            this.t0 = t0;
            this.px = px;
            this.py = py;
            this.pz = pz;
        }
    }

    private static final Long2ObjectLinkedOpenHashMap<Pop> POPS = new Long2ObjectLinkedOpenHashMap<>();
    /** (sectionNode, compileTaskStartTimeNs) of meshes that went live; filled from mesh threads too. */
    private static final ConcurrentLinkedQueue<long[]> LIVE = new ConcurrentLinkedQueue<>();
    /** Place sounds of the last ticks (x, y, z, tick, sound): another player's placement plays one at the block. */
    private static final List<Object[]> SOUNDS = new ArrayList<>();
    /**
     * Another player's block that came before its place sound (a Flashback replay delivers the recorded player's own
     * placement as the block update, then the sound): it pops if the sound follows in the same tick before a frame has
     * shown the block. Cleared every frame.
     */
    private record Unsounded(BlockState state, long tick) {}
    private static final Long2ObjectOpenHashMap<Unsounded> UNSOUNDED = new Long2ObjectOpenHashMap<>();
    private static final Reference2BooleanOpenHashMap<Block> RENDERED = new Reference2BooleanOpenHashMap<>();
    private static final Reference2BooleanOpenHashMap<BlockState> QUADS = new Reference2BooleanOpenHashMap<>();
    private static final double REMOTE_RANGE = 16;
    static final String REGROW_TICKS = Tune.def("deny.regrow", 4);
    private static Direction lastFace;
    /** The block the last click hit, if placing could replace it (grass, a snow layer); otherwise null. */
    private static BlockPos lastReplaceable;
    private static long lastFaceTick = -1;

    /** Pop copies drawn into Iris's shadow pass (test hook). */
    public static int shadowDrawn;
    /** Pops started per placing animation, in the order of {@link Place.Style} (test hook). */
    public static final int[] styled = new int[Place.STYLES.length];
    public static int started, handedOff, watchdogs, remote, lateSounds, entityPops, regrows, denied, overCap, stopReleases;
    /** Longest time from a pop's start to its hand-off, in ticks (test hook; reset by the tests). */
    public static double maxLife;
    public static long spentNanos;

    private Pops() {}

    public static void clear() {
        POPS.clear();
        LIVE.clear();
        SOUNDS.clear();
        UNSOUNDED.clear();
        QUADS.clear();
        RENDERED.clear();
        Hidden.clear();
    }

    /** End of every frame: a block the player has seen whole no longer pops when its sound comes late. */
    public static void frame() {
        UNSOUNDED.clear();
    }

    public static int active() {
        return POPS.size();
    }

    /** The placing animation of the pop at {@code pos}, or null (test hook). */
    public static Place.Style styleAt(BlockPos pos) {
        Pop p = POPS.get(pos.asLong());
        return p == null ? null : p.style;
    }

    public static boolean popping(BlockPos pos) {
        return POPS.containsKey(pos.asLong());
    }

    /** MultiPlayerGameMode.useItemOn: the block and face the player clicked, for the pivot of what it places. */
    public static void clickedFace(BlockPos clicked, Direction face) {
        ClientLevel level = Minecraft.getInstance().level;
        lastReplaceable = level != null && level.getBlockState(clicked).canBeReplaced() ? clicked.immutable() : null;
        lastFace = face;
        lastFaceTick = Clock.ticks();
    }

    /** ClientLevel.playSeededSound: a sound at a block centre may be another player's placement. */
    public static void sound(double x, double y, double z, SoundEvent sound) {
        // mods that tick entities on worker threads play their sounds there; a placement's sound comes on the game thread
        if (!Minecraft.getInstance().isSameThread()) return;
        SOUNDS.removeIf(e -> Clock.ticks() - (long) e[3] > 2);
        SOUNDS.add(new Object[] {x, y, z, Clock.ticks(), sound});
        if (UNSOUNDED.isEmpty()) return;
        BlockPos pos = BlockPos.containing(x, y, z);
        Unsounded u = UNSOUNDED.get(pos.asLong());
        Minecraft mc = Minecraft.getInstance();
        if (u == null || u.tick != Clock.ticks() || mc.level == null || mc.level.getBlockState(pos) != u.state || !placeSound(pos, u.state)) return;
        UNSOUNDED.remove(pos.asLong());
        if (!placed(pos, u.state, Clock.now(), null, REMOTE)) return;
        remote++;
        lateSounds++;
        // the other half of a door or bed came before the sound too
        Pop first = POPS.get(pos.asLong());
        if (first == null) return;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            Unsounded h = UNSOUNDED.get(n.asLong());
            if (h != null && h.state.getBlock() == u.state.getBlock() && mc.level.getBlockState(n) == h.state) {
                UNSOUNDED.remove(n.asLong());
                start(n, h.state, first.t0, first, REMOTE);
            }
        }
    }

    private static boolean placeSound(BlockPos pos, BlockState state) {
        //? if <26.4 {
        SoundEvent want = state.getSoundType().getPlaceSound();
        //?} else {
        /*SoundEvent want = state.getSounds(Minecraft.getInstance().level).placeSound().map(net.minecraft.core.Holder::value).orElse(null);
        *///?}
        for (Object[] e : SOUNDS) {
            if (e[4] != want || Clock.ticks() - (long) e[3] > 2) continue;
            double dx = (double) e[0] - pos.getX() - 0.5, dy = (double) e[1] - pos.getY() - 0.5, dz = (double) e[2] - pos.getZ() - 0.5;
            if (dx * dx + dy * dy + dz * dz < 0.3 * 0.3) return true;
        }
        return false;
    }

    /**
     * Every client block change (ClientLevelMixin). Pops: the local player's predicted placement; another player's
     * placement (a block update next to its place sound at that block: the sound up to 2 ticks before, or right after
     * it in a Flashback replay; within 16 blocks of the camera); the second half of a popping bed or door arriving from
     * the server.
     */
    public static void blockChanged(BlockPos pos, BlockState old, BlockState now, boolean predicted) {
        Pop p = POPS.get(pos.asLong());
        // a plant still popping that something else takes the place of: that placement starts afresh
        if (p != null && !Probe.empty(now) && replaceablePlant(p.state) && now.getBlock() != p.state.getBlock()) {
            cancel(p);
            p = null;
        }
        if (p != null) {
            if (Probe.empty(now)) {
                if (Probe.syncing && !p.regrow) {
                    // the server refused the placement: the copy shrinks out where it was
                    denied++;
                    double t = Clock.now() - p.t0;
                    if (p.sub == null) Bursts.fade(p.pos, p.state, p.releaseNs != 0 || p.style != Place.Style.POP ? 1 : scale(p, t), p.px, p.py, p.pz);
                }
                cancel(p);
            } else {
                p.state = now;
                p.render.state(now);
            }
            return;
        }
        if (!Config.get().enabled || !popOn() && !Puff.on()) return;
        if (!(Probe.empty(old) || old.canBeReplaced()) || Probe.empty(now)) return;
        // of the blocks that can be built over only plants move, and not when one merely changes (leaf litter filling up)
        if (now.canBeReplaced() && (!replaceablePlant(now) || old.getBlock() == now.getBlock())) return;
        if (predicted) {
            placed(pos.immutable(), now, Clock.now(), null, LOCAL);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        // the camera, not the player: in a replay the two can be far apart
        if (mc.player == null || mc.gameRenderer.mainCamera().position().distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
            > REMOTE_RANGE * REMOTE_RANGE) return;
        Pop half = null;
        for (Direction d : Direction.values()) {
            Pop q = POPS.get(pos.relative(d).asLong());
            if (q != null && !q.regrow && q.releaseNs == 0 && q.state.getBlock() == now.getBlock()) half = q;
        }
        if (half != null) {
            start(pos.immutable(), now, half.t0, half, REMOTE);
        } else if (placeSound(pos, now)) {
            if (placed(pos.immutable(), now, Clock.now(), null, REMOTE)) remote++;
        } else {
            UNSOUNDED.put(pos.asLong(), new Unsounded(now, Clock.ticks()));
        }
    }

    private static boolean replaceablePlant(BlockState s) {
        return s.canBeReplaced() && (s.getBlock() instanceof VegetationBlock || s.getBlock() instanceof HangingRootsBlock);
    }

    /** A denied break (PRD §5.3): the block the server kept grows back from where the shrink was. */
    public static void regrow(BlockPos pos, BlockState state, double from) {
        if (POPS.containsKey(pos.asLong()) || Compat.onSubLevel(Minecraft.getInstance().level, pos) || kind(pos, state) == Kind.NONE) return;
        if (start(pos, state, Clock.now(), null, REGROW)) {
            Pop p = POPS.get(pos.asLong());
            p.from = Math.max(0, Math.min(1, from));
            regrows++;
        }
    }

    enum Kind {
        /** Left out of the chunk mesh while a copy is drawn (the hide path). */
        MESH,
        /** Drawn only by its block-entity renderer, whose pose is scaled. */
        ENTITY,
        NONE
    }

    /**
     * The render path decides (PRD §5.1). A block entity with a renderer and an empty block model (chest, sign,
     * banner, skull, shulker box) is all renderer: it pops through the renderer's pose. One without a renderer
     * (furnace, barrel, hopper) is all mesh: the hide path. One with both (lectern, enchanting table, campfire) can't
     * pop: the mesher drops a hidden block's block entity from the section, so the renderer part would vanish.
     */
    static Kind kind(BlockPos pos, BlockState s) {
        if (!drawnLikeModel(s)) return Kind.NONE;
        if (!s.hasBlockEntity()) return eligible(s) ? Kind.MESH : Kind.NONE;
        Minecraft mc = Minecraft.getInstance();
        BlockEntity be = mc.level == null ? null : mc.level.getBlockEntity(pos);
        boolean renderer = be != null && mc.getBlockEntityRenderDispatcher().getRenderer(be) != null;
        boolean quads = hasQuads(s);
        if (!renderer) return quads && !stillInPack(s) ? Kind.MESH : Kind.NONE;
        return quads ? Kind.NONE : Kind.ENTITY;
    }

    /** A modded block drawn by its block-entity renderer: a copy of its model would show a plain cube (the removed block's entity is gone, so one is made from the state). */
    public static boolean modRenderer(BlockState s) {
        if (!(s.getBlock() instanceof EntityBlock eb) || BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft")) return false;
        if (RENDERED.containsKey(s.getBlock())) return RENDERED.getBoolean(s.getBlock());
        Minecraft mc = Minecraft.getInstance();
        boolean r;
        try {
            BlockEntity be = eb.newBlockEntity(BlockPos.ZERO, s);
            r = be != null && mc.getBlockEntityRenderDispatcher().getRenderer(be) != null;
        } catch (RuntimeException e) {
            r = false;
        }
        RENDERED.put(s.getBlock(), r);
        return r;
    }

    /** Chests, banners and the like: MODEL (with an empty model) in 26.x, ENTITYBLOCK_ANIMATED or INVISIBLE (banner) before 1.21.2. */
    public static boolean drawnLikeModel(BlockState s) {
//? if >=1.21.2 {
        return s.getRenderShape() == RenderShape.MODEL;
//?} else {
/*        RenderShape shape = s.getRenderShape();
        return shape == RenderShape.MODEL || (shape == RenderShape.ENTITYBLOCK_ANIMATED || shape == RenderShape.INVISIBLE) && s.hasBlockEntity();
*///?}
    }

    /** Whether a placement of {@code s} at {@code pos} pops (test hook). */
    public static boolean wouldPop(BlockPos pos, BlockState s) {
        return kind(pos, s) != Kind.NONE;
    }

    /** Whether the block's own model draws anything (a chest's is only a particle texture). */
    public static boolean hasQuads(BlockState s) {
        if (QUADS.containsKey(s)) return QUADS.getBoolean(s);
        boolean any = false;
//? if >=1.21.2 {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42), parts);
        for (BlockStateModelPart part : parts) {
            if (!part.getQuads(null).isEmpty()) any = true;
            for (Direction d : Direction.values()) if (!part.getQuads(d).isEmpty()) any = true;
        }
//?} else {
/*        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(s);
        RandomSource random = RandomSource.create(42);
        if (!model.getQuads(s, null, random).isEmpty()) any = true;
        for (Direction d : Direction.values()) if (!model.getQuads(s, d, random).isEmpty()) any = true;
*///?}
        QUADS.put(s, any);
        return any;
    }

    /** Model blocks without a block entity that can pop with the shader pack in use, if any. */
    public static boolean eligible(BlockState s) {
        return s.getRenderShape() == RenderShape.MODEL && !s.hasBlockEntity() && !stillInPack(s);
    }

    /**
     * Placed without a pop under a shader pack: glowing blocks, whose copy looks different from the chunk mesh, and
     * walk-through ones that are not dry plants. Glass, leaves and other see-through solids pop.
     */
    private static boolean stillInPack(BlockState s) {
        return ShaderPack.active() && (s.getLightEmission() > 0
            || !s.canOcclude() && s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() && !dryPlant(s));
    }

    private static boolean dryPlant(BlockState s) {
//? if >=1.21.2 && <26.2 {
        /*// no block id reaches the copies on these versions: a pack would draw a plant dark and still until the hand-off
        return false;
*///?} else {
        Block b = s.getBlock();
        return s.getFluidState().isEmpty() && (b instanceof VegetationBlock || b instanceof HangingRootsBlock
            || b instanceof SugarCaneBlock || b instanceof GrowingPlantBlock);
//?}
    }

    private static final int LOCAL = 0, REMOTE = 1, REGROW = 2;

    private static boolean popOn() {
        return Config.get().pop && !Compat.popAside();
    }

    /** A block was placed: its puff of particles, and its pop (true when the pop started). */
    private static boolean placed(BlockPos pos, BlockState state, double t0, Pop half, int mode) {
        // one puff per door or bed
        boolean second = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
            || state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
        boolean popped = popOn() && start(pos, state, t0, half, mode);
        if (!second && drawnLikeModel(state) && !Compat.onSubLevel(Minecraft.getInstance().level, pos)) {
            Pop p = popped ? POPS.get(pos.asLong()) : null;
            // the effect comes when the block lands
            Puff.queue(pos, state, support(pos, mode), t0 + (p == null || p.style == Place.Style.POP ? Puff.delay() : Place.travel(p.style)));
        }
        return popped;
    }

    /**
     * The face a placed block was set against. Another player's click isn't known: the floor. A block that took the
     * clicked block's place (grass, a snow layer) wasn't set against the clicked face: the floor too.
     */
    private static Direction support(BlockPos pos, int mode) {
        return mode == LOCAL && lastFaceTick == Clock.ticks() && lastFace != null && !pos.equals(lastReplaceable) ? lastFace.getOpposite() : Direction.DOWN;
    }

    private static boolean start(BlockPos pos, BlockState state, double t0, Pop half, int mode) {
        Kind kind = kind(pos, state);
        if (kind == Kind.NONE) return false;
        if (POPS.size() >= CAP) {
            overCap++;
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        // another player's placement grows from the floor
        Direction support = support(pos, mode);
        float px = 0.5f + 0.5f * support.getStepX(), py = 0.5f + 0.5f * support.getStepY(), pz = 0.5f + 0.5f * support.getStepZ();
        if (mode == REGROW) {
            py = 0.5f;
        } else if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            // both halves grow from the lower half's floor
            px = 0.5f;
            pz = 0.5f;
            py = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? -1f : 0f;
        } else if (half != null) {
            // the other half of a bed grows from the first half's pivot
            px = half.px + half.pos.getX() - pos.getX();
            py = half.py + half.pos.getY() - pos.getY();
            pz = half.pz + half.pos.getZ() - pos.getZ();
        }
        Pop p = new Pop(pos, state, t0, px, py, pz);
        p.entity = kind == Kind.ENTITY;
        p.regrow = mode == REGROW;
        p.sub = Compat.subLevel(level, pos);
        p.render.init(level, pos, state);
        Place.fit(p, mode == REGROW || p.sub != null ? Place.Style.POP : Place.style(), level, mc.player, support);
        // a copy that moves off its spot shows sides the neighbours hid
        p.render.allSides = p.style != Place.Style.POP;
        POPS.put(pos.asLong(), p);
        if (p.entity) entityPops++;
        else Hidden.add(pos.asLong());
        started++;
        styled[p.style.ordinal()]++;
        return true;
    }

    private static void release(Pop p) {
        if (p.releaseNs != 0) return;
        if (p.entity) {
            p.releaseNs = Util.getNanos();
            p.releaseWallNs = System.nanoTime();
            return;
        }
        Hidden.remove(p.pos.asLong());
        p.releaseNs = Util.getNanos();
        p.releaseWallNs = System.nanoTime();
        remesh(p.pos);
    }

    public static void remesh(BlockPos b) {
        // vanilla also rebuilds the sections that touch the block; Sodium and its relatives rebuild exactly the area
        // asked for, so a neighbour across a section edge would keep its face towards a hidden block culled (a hole)
        int r = Compat.meshReplaced ? 1 : 0;
        Minecraft.getInstance().levelExtractor.setBlocksDirty(b.getX() - r, b.getY() - r, b.getZ() - r, b.getX() + r, b.getY() + r, b.getZ() + r);
    }

    private static void cancel(Pop p) {
        release(p);
        POPS.remove(p.pos.asLong());
    }

    /** A section mesh went live (any thread). */
    public static void meshLive(long sectionNode, long compileStartNs) {
        if (!POPS.isEmpty()) LIVE.add(new long[] {sectionNode, compileStartNs});
        Pulses.meshLive(sectionNode, compileStartNs);
    }

    /** Render thread, every frame before drawing and every client tick: curve ends, hand-offs, watchdogs. */
    public static void update() {
        long[] live;
        while ((live = LIVE.poll()) != null) {
            for (Iterator<Pop> it = POPS.values().iterator(); it.hasNext(); ) {
                Pop p = it.next();
                if (p.releaseNs != 0 && live[1] > p.releaseNs && SectionPos.blockToSection(p.pos.asLong()) == live[0]) {
                    it.remove();
                    handedOff++;
                    maxLife = Math.max(maxLife, Clock.now() - p.t0);
                }
            }
        }
        if (POPS.isEmpty()) return;
        double now = Clock.now();
        long wall = System.nanoTime();
        boolean stopped = Clock.stopped();
        for (Iterator<Pop> it = POPS.values().iterator(); it.hasNext(); ) {
            Pop p = it.next();
            double ticks = ticks(p);
            boolean late = Clock.ticks() - p.startTick > Math.max(HIDE_LIMIT_TICKS, (long) Math.ceil(ticks) + 6);
            if (p.entity) {
                if (now - p.t0 >= ticks || late) it.remove();
                continue;
            }
            if (p.releaseNs == 0 && (now - p.t0 >= ticks || late || stopped)) {
                if (stopped && now - p.t0 < ticks) stopReleases++;
                else if (now - p.t0 < ticks) watchdogs++;
                release(p);
            } else if (p.releaseNs != 0 && wall - p.releaseWallNs > HANDOFF_LIMIT_NS) {
                it.remove();
                watchdogs++;
                SnappyBlocks.LOG.warn("Snappy Blocks: no mesh took over the pop at {} within 1 s", p.pos);
            }
        }
    }

    static double ticks(Pop p) {
        return p.regrow ? Math.max(1, Tune.get(REGROW_TICKS)) : Place.ticks(p.style);
    }

    /** The place animation speed (config `popSpeed`) as a factor. */
    public static double speed() {
        return Math.max(40, Math.min(150, Config.get().popSpeed)) / 100.0;
    }

    /** Ticks a place pop lasts, at the chosen speed. */
    public static double popTicks() {
        return Tune.get(Tune.POP_TICKS) / speed();
    }

    static double scale(Pop p, double t) {
        if (!p.regrow) return scale(t);
        double u = Math.min(1, Math.max(0, t / ticks(p)));
        // ease out with a small overshoot (back curve)
        double c = 1.2, v = u - 1;
        return p.from + (1 - p.from) * (1 + (c + 1) * v * v * v + c * v * v);
    }

    /**
     * For the outline, the crack overlay and a block-entity renderer at {@code pos}, with the pose at the block's
     * corner: the pop's current scale about its pivot, or nothing.
     */
    public static void transform(PoseStack ps, BlockPos pos) {
        if (POPS.isEmpty()) return;
        Pop p = POPS.get(pos.asLong());
        if (p == null || p.releaseNs != 0) return;
        pose(ps, p, Clock.now() - p.t0);
    }

    // the animation {@code t} ticks in, with the pose at the block's corner
    private static void pose(PoseStack ps, Pop p, double t) {
        if (p.style != Place.Style.POP) {
            Place.apply(ps, p, t);
            return;
        }
        double s = scale(p, t);
        if (s == 1) return;
        float f = (float) s;
        ps.translate(p.px, p.py, p.pz);
        ps.scale(f, f, f);
        ps.translate(-p.px, -p.py, -p.pz);
    }

    /** Scale at {@code t} ticks into the pop: grows from pop.start past pop.peak, then settles to 1. */
    public static double scale(double t) {
        double ticks = popTicks(), peakAt = Math.max(0.05, Tune.get(Tune.POP_PEAK_AT)) * ticks;
        double start = 1 - (1 - Tune.get(Tune.POP_START)) * Config.get().amplitude();
        double peak = 1 + (Tune.get(Tune.POP_PEAK) - 1) * Config.get().amplitude();
        if (t <= 0) return start;
        if (t < peakAt) {
            double u = 1 - t / peakAt;
            return start + (peak - start) * (1 - u * u * u);
        }
        if (t < ticks) {
            double u = (t - peakAt) / (ticks - peakAt);
            return peak + (1 - peak) * (u * u * (3 - 2 * u));
        }
        return 1;
    }

    /** The copies, drawn after the terrain and the entities (26.3: in the same pass as vanilla's own transient blocks). */
    /** The copies again, into Iris's shadow pass (compat.IrisShadowMixin): no bookkeeping, only the draw. */
    public static void submitShadow(RenderPass pass) {
        Pulses.submitShadow(pass);
        if (POPS.isEmpty()) return;
        PoseStack ps = pass.ps;
        Vec3 cam = pass.cam;
        double now = Clock.now();
        for (Pop p : POPS.values()) {
            if (p.entity) continue;
            ps.pushPose();
            Compat.toBlock(p.sub, ps, cam, p.pos);
            if (p.releaseNs == 0) pose(ps, p, now - p.t0);
            p.render.draw(pass);
            ps.popPose();
            shadowDrawn++;
        }
    }

    public static void submit(RenderPass pass) {
        long t0 = System.nanoTime();
        try {
            update();
            if (POPS.isEmpty()) return;
            PoseStack ps = pass.ps;
            Vec3 cam = pass.cam;
            double now = Clock.now();
            Matrix3f unturn = new Matrix3f(ps.last().normal()).invert(), turn = new Matrix3f();
            for (Pop p : POPS.values()) {
                if (p.entity) continue;
                ps.pushPose();
                Compat.toBlock(p.sub, ps, cam, p.pos);
                if (p.releaseNs == 0) pose(ps, p, now - p.t0);
                if (p.style != Place.Style.POP) p.render.turn(p.releaseNs == 0 ? unturn.mul(ps.last().normal(), turn) : null);
                p.render.draw(pass);
                ps.popPose();
            }
        } finally {
            spentNanos += System.nanoTime() - t0;
        }
    }
}
