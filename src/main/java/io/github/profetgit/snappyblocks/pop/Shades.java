package io.github.profetgit.snappyblocks.pop;

import net.minecraft.core.Direction;
import org.joml.Matrix3fc;
import org.joml.Vector3f;

/**
 * Face shading for a turned copy. The game bakes a side's shade by the direction it has in the model, so a spinning
 * block carried its dark sides round to face the player. A turned side takes the world's shade for where it faces now
 * (a blend of the three nearest world sides), which at rest is exactly the baked one.
 */
final class Shades {
    private static final Direction[] SIDES = Direction.values();

    private Shades() {}

    interface World {
        float of(Direction d);
    }

    /** Fills {@code out} (index = Direction ordinal) for a copy whose normals the matrix turns; false: not turned, or a shader pack shades it itself. */
    static boolean turned(Matrix3fc normals, World world, float[] out) {
        if (normals == null || ShaderPack.active()) return false;
        Vector3f n = new Vector3f();
        for (Direction d : SIDES) {
            normals.transform(n.set(d.getStepX(), d.getStepY(), d.getStepZ()));
            if (n.lengthSquared() < 1.0E-8f) return false;
            n.normalize();
            out[d.ordinal()] = n.x * n.x * world.of(n.x >= 0 ? Direction.EAST : Direction.WEST)
                + n.y * n.y * world.of(n.y >= 0 ? Direction.UP : Direction.DOWN)
                + n.z * n.z * world.of(n.z >= 0 ? Direction.SOUTH : Direction.NORTH);
        }
        return true;
    }
}
