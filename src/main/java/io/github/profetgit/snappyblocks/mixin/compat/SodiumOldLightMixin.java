package io.github.profetgit.snappyblocks.mixin.compat;

//? if <26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.profetgit.snappyblocks.pop.SodiumHidden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// SodiumLightMixin's job for the older light cache of Sodium 0.5 to 0.8 and Embeddium, which share its bit layout:
// a hidden block's cell is lit like the air it looks like. Read as solid it had no light, and with smooth lighting off
// the ground and the sides facing it were drawn black.
@Pseudo
@Mixin(targets = {"net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess",
    "me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess",
    "org.embeddedt.embeddium.impl.model.light.data.LightDataAccess"}, remap = false)
public abstract class SodiumOldLightMixin {
    @Shadow(remap = false)
    protected abstract int compute(int x, int y, int z);

    @ModifyReturnValue(method = "compute(III)I", remap = false, require = 0, at = @At("RETURN"))
    private int snappy_blocks$openLight(int word, @Local(ordinal = 0, argsOnly = true) int x,
                                        @Local(ordinal = 1, argsOnly = true) int y, @Local(ordinal = 2, argsOnly = true) int z) {
        return SodiumHidden.openWord(word, x, y, z, this::compute);
    }
}
*///?} else {
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

// Placeholder: 26.2 and newer use SodiumLightMixin.
@Mixin(Minecraft.class)
public abstract class SodiumOldLightMixin {
}
//?}
