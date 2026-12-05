package io.github.profetgit.snappyblocks.mixin;

//? if <26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import io.github.profetgit.snappyblocks.pop.CrackDecal;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// see CrackDecal
@Mixin(SheetedDecalTextureGenerator.class)
public abstract class CrackDecalMixin implements CrackDecal {
    @Shadow
    @Final
    private Matrix4f cameraInversePose;

    @Shadow
    @Final
    private Matrix3f normalInversePose;

    @Override
    public void snappy_blocks$follow(PoseStack.Pose pose) {
        cameraInversePose.set(pose.pose()).invert();
        normalInversePose.set(pose.normal()).invert();
    }
}
*///?} else {
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** Placeholder: from 26.1 the crack overlay is moved before its pose is taken. */
@Mixin(Minecraft.class)
public abstract class CrackDecalMixin {
}
//?}
