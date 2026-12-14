package io.github.profetgit.snappyblocks;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.joml.Vector3dc;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import io.github.profetgit.snappyblocks.platform.Platform.ModInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Other mods that do one of our jobs (PRD §9): when one is installed, that feature of ours stands aside. Checked once
 * at start by mod id or, for mods whose id isn't published (fresh block animations, Block Motion), by name; each one
 * found is logged once.
 */
public final class Compat {
    /** Placement and mining animations: our pop and pulse stand aside. */
    private static final Set<String> PLACE_IDS = Set.of("a_good_place", "stupid-block-animations", "blockmotion", "block_motion",
        "fresh-blocks-animation", "fresh_block_animations", "freshblockanimations");
    private static final Set<String> PLACE_NAMES = Set.of("a good place", "stupid block animations", "block motion", "fresh block animations");
    /** Item landing: ItemPhysic Lite lays items flat, so our hop and squash stand aside. */
    private static final Set<String> LAND_IDS = Set.of("itemphysiclite", "itemphysic");
    /** Pickup animations: our pickup flight stands aside (merge and despawn stay). */
    private static final Set<String> PICKUP_IDS = Set.of("pickupanimations", "tiny_pickup_animation");

    public static boolean placeAside, pulseAside, landAside, pickupAside;
    /** Sodium is installed but our hide path isn't wired into its mesher (no hook applied for this build): the pop stands aside. */
    private static boolean sodiumPresent;
    private static boolean unwiredLogged;
    /** A mod that meshes chunks itself (Sodium, Embeddium): vanilla's "section mesh is live" signal may never come. */
    public static boolean meshReplaced;
    /** Harvest Sweep animates crop harvests: crop breaks (#crops) are left to it. */
    public static boolean harvestSweep;
    /** Having a Blast hides explosion drops until its debris lands: those are left alone. */
    private static MethodHandle blastHidden;
    /** Sable's "which moving structure holds this position": its blocks live far from where they are drawn. */
    private static MethodHandle subLevelAt;
    /** Timber's chop mode: which cells it has narrowed (ChoppedCells.box) and whether a break would be a chop (ChopClient.keeps). */
    private static MethodHandle timberBox, timberKeeps;
    private static int timberWhole;
    /** Cells seen chopped, with the tick they last were: the final chop's block is air before Timber clears its record. */
    private static final Map<Long, Long> CHOPPED = new HashMap<>();
    private static final long CHOPPED_TICKS = 100;
    /** Ids of the mods found (test hook), and how often a drop Having a Blast hides was left alone. */
    public static final List<String> found = new ArrayList<>();
    public static int blastSkips, timberSkips, timberThinCopies;
    private static MethodHandle timberCore;
    /** Whether a block copy of a chopped log can be swapped for Timber's narrowed shape (the 26.2+ copy mixin does it; NeoForge 26.3 draws copies through its own path). */
//? if >=26.2 && (!neoforge || <26.3) {
    public static final boolean THIN = true;
//?} else {
    /*public static final boolean THIN = false;
*///?}

    private static MethodHandle renderPose;
    private static final MethodHandle[] POSE = new MethodHandle[4];

    private Compat() {}

    static void detect() {
        for (String id : new String[] {"sodium", "embeddium", "rubidium"}) {
            meshReplaced |= SnappyBlocks.platform().isModLoaded(id);
        }
        // Embeddium and Rubidium are Sodium 0.5 forks: same rule, the pop stands aside unless a mesher hook ran (compat.Embeddium*)
        sodiumPresent = meshReplaced;
        for (ModInfo mod : SnappyBlocks.platform().mods()) {
            String id = mod.id(), name = mod.name().toLowerCase(Locale.ROOT).trim();
            if (PLACE_IDS.contains(id) || PLACE_NAMES.contains(name)) {
                placeAside = true;
                pulseAside = true;
                found(mod, "our place pop and mining pulse stand aside");
            }
            if (LAND_IDS.contains(id)) {
                landAside = true;
                found(mod, "our item landing stands aside");
            }
            if (PICKUP_IDS.contains(id)) {
                pickupAside = true;
                found(mod, "our pickup flight stands aside");
            }
            if (id.equals("harvestsweep")) {
                harvestSweep = true;
                found(mod, "crop breaks are left to it");
            }
            if (id.equals("sable")) {
                try {
                    Class<?> api = Class.forName("dev.ryanhcode.sable.companion.SableCompanion");
                    Class<?> access = Class.forName("dev.ryanhcode.sable.companion.SubLevelAccess");
                    Object companion = api.getField("INSTANCE").get(null);
                    subLevelAt = MethodHandles.publicLookup().findVirtual(api, "getContaining", MethodType.methodType(access, Level.class, Vec3i.class))
                        .bindTo(companion).asType(MethodType.methodType(Object.class, Level.class, Vec3i.class));
                    Class<?> client = Class.forName("dev.ryanhcode.sable.companion.ClientSubLevelAccess");
                    Class<?> pose = Class.forName("dev.ryanhcode.sable.companion.math.Pose3dc");
                    renderPose = MethodHandles.publicLookup().findVirtual(client, "renderPose", MethodType.methodType(pose))
                        .asType(MethodType.methodType(Object.class, Object.class));
                    String[] names = {"position", "orientation", "rotationPoint", "scale"};
                    Class<?>[] types = {Vector3dc.class, Quaterniondc.class, Vector3dc.class, Vector3dc.class};
                    for (int i = 0; i < names.length; i++) {
                        POSE[i] = MethodHandles.publicLookup().findVirtual(pose, names[i], MethodType.methodType(types[i]))
                            .asType(MethodType.methodType(Object.class, Object.class));
                    }
                    found(mod, "placing, mining and breaking follow its sub-levels");
                } catch (ReflectiveOperationException | LinkageError e) {
                    SnappyBlocks.LOG.warn("Snappy Blocks: Sable found, but not its sub-level lookup ({})", e.toString());
                }
            }
            if (id.equals("vanilla_timber")) {
                try {
                    Class<?> cells = Class.forName("io.github.profetgit.vanillatimber.client.ChoppedCells");
                    Class<?> cut = Class.forName("io.github.profetgit.vanillatimber.core.Cut");
                    timberWhole = cut.getField("WHOLE").getInt(null);
                    timberBox = MethodHandles.publicLookup().findStatic(cells, "box", MethodType.methodType(int.class, BlockPos.class));
                    try {
                        Class<?> models = Class.forName("io.github.profetgit.vanillatimber.client.ChopModels");
                        timberCore = MethodHandles.publicLookup().unreflect(models.getMethod("crackPart", BlockState.class, BlockPos.class));
                    } catch (Throwable e) {
                        timberCore = null;
                    }
                    try {
                        Class<?> chop = Class.forName("io.github.profetgit.vanillatimber.client.ChopClient");
                        timberKeeps = MethodHandles.publicLookup().findStatic(chop, "keeps", MethodType.methodType(boolean.class, BlockPos.class));
                    } catch (ReflectiveOperationException | LinkageError e) {
                        timberKeeps = null;
                    }
                    found(mod, "logs it chops are left to vanilla's mining and breaking look");
                } catch (ReflectiveOperationException | LinkageError e) {
                    SnappyBlocks.LOG.warn("Snappy Blocks: Timber found, but not its chop mode ({})", e.toString());
                }
            }
            if (id.equals("havingablast")) {
                try {
                    Class<?> drops = Class.forName("io.github.profetgit.havingablast.client.Drops");
                    blastHidden = MethodHandles.publicLookup().findStatic(drops, "hidden", MethodType.methodType(boolean.class, Entity.class));
                    found(mod, "the drops it hides are left alone");
                } catch (ReflectiveOperationException | LinkageError e) {
                    SnappyBlocks.LOG.warn("Snappy Blocks: Having a Blast found, but not its Drops.hidden ({})", e.toString());
                }
            }
        }
    }

    private static void found(ModInfo mod, String what) {
        found.add(mod.id());
        SnappyBlocks.LOG.info("Snappy Blocks: {} ({}) is installed: {}", mod.name(), mod.id(), what);
    }

    /**
     * Whether the place pop stands aside. With Sodium it also does while no Sodium hook has run: the hide path needs the
     * mesher hooks (compat mixins apply only to the builds whose methods match), and a pop with the block still in the
     * mesh would show the block twice. The first Sodium mesh task has run long before a player can place anything.
     */
    public static boolean popAside() {
        if (placeAside) return true;
        if (!sodiumPresent || io.github.profetgit.snappyblocks.pop.SodiumHidden.wired) return false;
        if (!unwiredLogged) {
            unwiredLogged = true;
            SnappyBlocks.LOG.warn("Snappy Blocks: Sodium (or a fork) is installed but this build of it has no hook for the place pop: the pop stands aside, the other effects stay");
        }
        return true;
    }

    /** Whether a block left out of the chunk mesh really leaves it: with Sodium, only once one of the hooks has run. */
    public static boolean hideWorks() {
        return !sodiumPresent || io.github.profetgit.snappyblocks.pop.SodiumHidden.wired;
    }

    /**
     * Whether the block is part of a Sable sub-level. Our copies are drawn at a block's own coordinates, which there are
     * far from where Sable shows it, so such a block gets no animation of ours.
     */
    public static boolean onSubLevel(Level level, BlockPos pos) {
        return subLevel(level, pos) != null;
    }

    /** The Sable sub-level holding the block, or null. */
    public static Object subLevel(Level level, BlockPos pos) {
        if (subLevelAt == null || level == null) return null;
        try {
            return (Object) subLevelAt.invokeExact(level, (Vec3i) pos);
        } catch (Throwable t) {
            subLevelAt = null;
            SnappyBlocks.LOG.warn("Snappy Blocks: Sable's sub-level lookup failed, no longer asked ({})", t.toString());
            return null;
        }
    }

    /** A camera-relative pose moved to the block's corner: in the world, or where its Sable sub-level shows it. */
    public static void toBlock(Object sub, PoseStack ps, Vec3 cam, BlockPos pos) {
        if (sub != null) subLevelPose(sub, ps, cam, pos);
        else ps.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
    }

    /**
     * Moves a camera-relative pose to the corner of a sub-level's block, where Sable shows it this frame: position,
     * then turn and scale about the sub-level's rotation point.
     */
    public static void subLevelPose(Object sub, PoseStack ps, Vec3 cam, BlockPos pos) {
        try {
            Object pose = (Object) renderPose.invokeExact(sub);
            Vector3dc at = (Vector3dc) (Object) POSE[0].invokeExact(pose);
            Quaterniondc turn = (Quaterniondc) (Object) POSE[1].invokeExact(pose);
            Vector3dc pivot = (Vector3dc) (Object) POSE[2].invokeExact(pose);
            Vector3dc scale = (Vector3dc) (Object) POSE[3].invokeExact(pose);
            ps.translate(at.x() - cam.x, at.y() - cam.y, at.z() - cam.z);
            ps.rotateAround(new Quaternionf(turn), 0, 0, 0);
            ps.scale((float) scale.x(), (float) scale.y(), (float) scale.z());
            ps.translate(pos.getX() - pivot.x(), pos.getY() - pivot.y(), pos.getZ() - pivot.z());
        } catch (Throwable t) {
            throw new IllegalStateException("Sable's sub-level pose", t);
        }
    }

    /** True while Having a Blast keeps this item hidden. */
    public static boolean blastHides(Entity e) {
        if (blastHidden == null) return false;
        try {
            boolean hidden = (boolean) blastHidden.invokeExact(e);
            if (hidden) blastSkips++;
            return hidden;
        } catch (Throwable t) {
            blastHidden = null;
            SnappyBlocks.LOG.warn("Snappy Blocks: Having a Blast's Drops.hidden failed, no longer asked ({})", t.toString());
            return false;
        }
    }

    /**
     * True for a log Timber's chop mode is cutting: a break of it is a chop (the log stays, narrowed) or the last chop,
     * so a full-width copy of it would show the whole log. Remembered for a while: on the last chop the block is air
     * before Timber clears its record.
     */
    public static boolean timberChop(BlockPos pos) {
        if (timberBox == null) return false;
        long key = pos.asLong();
        long now = Clock.ticks();
        try {
            if ((int) timberBox.invokeExact(pos) != timberWhole || timberKeeps != null && (boolean) timberKeeps.invokeExact(pos)) {
                if (CHOPPED.size() > 256) CHOPPED.values().removeIf(t -> now - t > CHOPPED_TICKS);
                CHOPPED.put(key, now);
                timberSkips++;
                return true;
            }
        } catch (Throwable t) {
            timberBox = null;
            SnappyBlocks.LOG.warn("Snappy Blocks: Timber's chop lookup failed, no longer asked ({})", t.toString());
            return false;
        }
        Long seen = CHOPPED.get(key);
        if (seen == null || now - seen > CHOPPED_TICKS) return false;
        net.minecraft.client.multiplayer.ClientLevel lv = net.minecraft.client.Minecraft.getInstance().level;
        if (lv != null) {
            BlockState now0 = lv.getBlockState(pos);
            if (!now0.isAir() && !now0.is(net.minecraft.tags.BlockTags.LOGS)) {
                CHOPPED.remove(key);
                return false;
            }
        }
        timberSkips++;
        return true;
    }

    /** Timber's narrowed shape of the chopped log at {@code pos} (a BlockStateModelPart), or null: whole, or no such API. */
    public static Object timberCore(BlockState state, BlockPos pos) {
        if (timberCore == null) return null;
        try {
            return timberCore.invoke(state, pos);
        } catch (Throwable t) {
            timberCore = null;
            SnappyBlocks.LOG.warn("Snappy Blocks: Timber's narrowed shape lookup failed, no longer asked ({})", t.toString());
            return null;
        }
    }
}
