package io.github.profetgit.snappyblocks.pop;

import com.mojang.blaze3d.vertex.PoseStack;

/**
 * Before 26.1 the crack overlay's consumer takes the block's pose when it is made, and works out the texture from that:
 * moving the pose afterwards moves the geometry but leaves the cracks behind. {@link #follow} hands it the moved pose.
 */
public interface CrackDecal {
    void snappy_blocks$follow(PoseStack.Pose pose);

    static void follow(Object consumer, PoseStack ps) {
        if (consumer instanceof CrackDecal decal) decal.snappy_blocks$follow(ps.last());
    }
}
