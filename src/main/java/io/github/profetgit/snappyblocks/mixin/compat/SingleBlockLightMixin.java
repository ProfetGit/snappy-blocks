package io.github.profetgit.snappyblocks.mixin.compat;

import io.github.profetgit.snappyblocks.pop.DynamicLightPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The light cache Indium (Sodium 0.5) and Sodium 0.6+ use for a block drawn outside the world mesh. See {@link DynamicLightPos}. */
@Pseudo
@Mixin(targets = {"link.infra.indium.renderer.render.SingleBlockLightDataCache",
    "net.caffeinemc.mods.sodium.client.model.light.data.SingleBlockLightDataCache"}, remap = false)
public abstract class SingleBlockLightMixin {
    @Inject(method = "get(III)I", remap = false, require = 0, at = @At("HEAD"))
    private void snappy_blocks$notePos(int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        DynamicLightPos.note(x, y, z);
    }
}
