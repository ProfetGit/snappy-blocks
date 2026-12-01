package io.github.profetgit.snappyblocks.mixin;

import io.github.profetgit.snappyblocks.burst.Chip;
import io.github.profetgit.snappyblocks.burst.Cubes;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla stops moving a particle for good once its rise or fall is fully blocked, so one that flies into a ceiling
 * hangs there, and a chip or cube keeps spinning. Ours (and every particle drawn as a cube) drop off instead.
 */
@Mixin(Particle.class)
public abstract class ParticleMixin {
    @Shadow private boolean stoppedByCollision;
    @Shadow protected double yd;

    @Inject(method = "move", at = @At("TAIL"))
    private void snappy_blocks$offCeiling(double x, double y, double z, CallbackInfo ci) {
        if (!stoppedByCollision || yd <= 0 || !((Object) this instanceof Chip || Cubes.draws(this))) return;
        stoppedByCollision = false;
        yd = 0;
    }
}
