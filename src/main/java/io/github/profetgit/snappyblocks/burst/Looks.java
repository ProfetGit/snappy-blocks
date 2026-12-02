package io.github.profetgit.snappyblocks.burst;

import io.github.profetgit.snappyblocks.RenderPass;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
//? if fabric && >=26.1 {
import io.github.profetgit.blocklook.BlockLook;
import io.github.profetgit.blocklook.LookPass;
import org.joml.Matrix4f;
import org.joml.Vector3f;
//?}

/**
 * Break animations drawn by the shared BlockLook library (tools/BlockLook), where it is nested (26.x Fabric): the copy
 * starts as exactly the block that stood there and takes the world's light as it moves. Elsewhere {@link #draw} is false
 * and {@link Bursts} draws its own copy. {@code -Dsnappy_blocks.blocklook=false} turns it off (old-vs-new comparisons).
 */
public final class Looks {
    private Looks() {}

    /** Copies the library drew (test hook). */
    public static int drawn;

//? if fabric && >=26.1 {
    private static final boolean ON = !"false".equals(System.getProperty("snappy_blocks.blocklook"));
    private static final Matrix4f MOVE = new Matrix4f();
    private static final Vector3f CORNER = new Vector3f();

    /**
     * Draws {@code state} as the block that stood at {@code home}. The pass's pose holds the block's lower corner where
     * the animation has it; {@code base} is the pose before the animation, camera-relative.
     */
    static boolean draw(RenderPass pass, org.joml.Matrix4fc base, BlockState state, BlockPos home, double yaw) {
        if (!ON) return false;
        // the animation alone, from the block's own corner: how far its corners are from where they stood
        MOVE.set(base).translate((float) (home.getX() - pass.cam.x), (float) (home.getY() - pass.cam.y), (float) (home.getZ() - pass.cam.z))
            .invert().mul(pass.ps.last().pose());
        float moved = 0;
        for (int i = 0; i < 8; i++) {
            float x = i & 1, y = i >> 1 & 1, z = i >> 2 & 1;
            MOVE.transformPosition(x, y, z, CORNER);
            moved = Math.max(moved, CORNER.distance(x, y, z));
        }
        // never exactly at rest: the library would hold the old light round the spot while the copy rests, and a mined
        // block's hole should light up at once. At this size the copy's look is the same.
        moved = Math.max(moved, 1e-6f);
        boolean ok = BlockLook.draw(state, home, pass.ps, LookPass.of(pass.collector), moved, (float) Math.abs(Math.toDegrees(yaw)));
        if (ok) drawn++;
        return ok;
    }
//?} else {
    /*static boolean draw(RenderPass pass, org.joml.Matrix4fc base, BlockState state, BlockPos home, double yaw) {
        return false;
    }
*///?}
}
