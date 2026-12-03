package io.github.profetgit.snappyblocks;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import io.github.profetgit.snappyblocks.platform.Platform.ModInfo;
import net.minecraft.core.BlockPos;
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
    /** Ids of the mods found (test hook), and how often a drop Having a Blast hides was left alone. */
    public static final List<String> found = new ArrayList<>();
    public static int blastSkips;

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
                    found(mod, "blocks on its sub-levels are left still");
                } catch (ReflectiveOperationException | LinkageError e) {
                    SnappyBlocks.LOG.warn("Snappy Blocks: Sable found, but not its sub-level lookup ({})", e.toString());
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
        if (subLevelAt == null || level == null) return false;
        try {
            return (Object) subLevelAt.invokeExact(level, (Vec3i) pos) != null;
        } catch (Throwable t) {
            subLevelAt = null;
            SnappyBlocks.LOG.warn("Snappy Blocks: Sable's sub-level lookup failed, no longer asked ({})", t.toString());
            return false;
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
}
