package io.github.profetgit.snappyblocks.pop;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;

/**
 * Sodium meshes on its own worker threads from its own level slice. A meshing task takes the hidden positions when it is
 * created (with its capture time, on the render thread) and publishes them here for its worker while it runs, for the
 * face-culling hook (compat.SodiumBlockRenderContextMixin).
 */
public final class SodiumHidden {
    /** Set by the first mesh task that ran through our hooks: the hide path is wired into this Sodium. */
    public static volatile boolean wired;
    public static final ThreadLocal<LongSet> CURRENT = new ThreadLocal<>();

    private SodiumHidden() {}

    public static boolean hides(long pos) {
        LongSet h = CURRENT.get();
        return h != null && h.contains(pos);
    }

    /** One cell of the light cache of Sodium before 26.2: block light in bits 0-3, sky light in 4-7, opaque in 30. */
    public interface Cells {
        int word(int x, int y, int z);
    }

    /** A hidden cell's word, lit like the open air round it; any other word unchanged. */
    public static int openWord(int word, int x, int y, int z, Cells cells) {
        if (!hides(BlockPos.asLong(x, y, z))) return word;
        BlockPos pos = new BlockPos(x, y, z);
        int block = Hidden.openLight(p -> hides(p.asLong()) ? 0 : cells.word(p.getX(), p.getY(), p.getZ()) & 15, false, pos, word & 15);
        int sky = Hidden.openLight(p -> hides(p.asLong()) ? 0 : cells.word(p.getX(), p.getY(), p.getZ()) >>> 4 & 15, true, pos, word >>> 4 & 15);
        return word & ~(0xFF | 1 << 30) | block | sky << 4;
    }
}
