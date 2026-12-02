package io.github.profetgit.snappyblocks.mixin.compat;

//? if >=26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.profetgit.snappyblocks.pop.Hidden;
import io.github.profetgit.snappyblocks.pop.SodiumHidden;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sodium's light for a cell of the world mesh. A hidden block's cell is lit like the air it looks like
 * ({@link Hidden#openLight}): read as the solid block it is, the ground under a copy in the air and the sides facing its
 * spot came out dark, most of all under a shader pack. Its ambient occlusion stays: the contact shade of the real block.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess", remap = false)
public abstract class SodiumLightMixin {
    @WrapOperation(method = "compute", remap = false, require = 0, at = @At(value = "INVOKE", remap = true,
        target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"))
    private boolean snappy_blocks$notSolid(BlockState state, Operation<Boolean> original,
                                           @Local(ordinal = 0, argsOnly = true) int x, @Local(ordinal = 1, argsOnly = true) int y,
                                           @Local(ordinal = 2, argsOnly = true) int z) {
        return !SodiumHidden.hides(BlockPos.asLong(x, y, z)) && original.call(state);
    }

    @WrapOperation(method = "compute", remap = false, require = 0, at = @At(value = "INVOKE", remap = true,
        target = "Lnet/minecraft/util/LightCoordsUtil;getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I"))
    private int snappy_blocks$openLight(LightCoordsUtil.BrightnessGetter getter, BlockAndLightGetter level, BlockState state, BlockPos pos,
                                        Operation<Integer> original) {
        int own = original.call(getter, level, state, pos);
        if (!SodiumHidden.hides(pos.asLong())) return own;
        // Sodium's snapshot of the world has no light engine: its own stored light
        return LightCoordsUtil.pack(Hidden.openLight(at -> level.getBrightness(LightLayer.BLOCK, at), false, pos, LightCoordsUtil.block(own)),
            Hidden.openLight(at -> level.getBrightness(LightLayer.SKY, at), true, pos, LightCoordsUtil.sky(own)));
    }
}
//?} else {
/*import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

// Placeholder: this Sodium light hook is for the 26.2+ builds.
@Mixin(Minecraft.class)
public abstract class SodiumLightMixin {
}
*///?}
