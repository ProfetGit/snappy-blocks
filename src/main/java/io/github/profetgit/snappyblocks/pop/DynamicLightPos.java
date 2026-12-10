package io.github.profetgit.snappyblocks.pop;

import net.minecraft.core.BlockPos;

/**
 * Sodium Dynamic Lights adds a held light to a cell of Sodium's light cache at the position it noted when the cell was
 * read, and notes it only for the terrain cache. The one-block cache that draws our copies of Fabric-API models
 * (Continuity) gets the same note here, or the copy is dark in a place only the held light reaches (GitHub issue 66).
 */
public final class DynamicLightPos {
    private static final ThreadLocal<?> NOTED = find();

    private DynamicLightPos() {}

    private static ThreadLocal<?> find() {
        try {
            return (ThreadLocal<?>) Class.forName("toni.sodiumdynamiclights.util.SodiumDynamicLightHandler").getField("POS").get(null);
        } catch (ReflectiveOperationException absent) {
            return null;
        }
    }

    public static void note(int x, int y, int z) {
        if (NOTED != null && NOTED.get() instanceof BlockPos.MutableBlockPos pos) pos.set(x, y, z);
    }
}
