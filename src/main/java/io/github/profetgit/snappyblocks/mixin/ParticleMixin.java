package io.github.profetgit.snappyblocks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.Probe;
import io.github.profetgit.snappyblocks.burst.Chip;
import io.github.profetgit.snappyblocks.burst.Cubes;
import io.github.profetgit.snappyblocks.pop.Hidden;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
//? if >=26.1 {
import net.minecraft.util.LightCoordsUtil;
//?} else {
/*import net.minecraft.client.renderer.LightTexture;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla stops moving a particle for good once its rise or fall is fully blocked, so one that flies into a ceiling
 * hangs there, and a chip or cube keeps spinning. Ours (and every particle drawn as a cube) drop off instead.
 *
 * <p>A particle also takes the light of the cell it is in: one lying where a block is placed reads that solid cell and
 * turns black, in full view while the block is still on its way. It is lit like the open air round the spot instead.
 */
@Mixin(Particle.class)
public abstract class ParticleMixin {
    @Shadow private boolean stoppedByCollision;
    @Shadow protected double yd;
    @Shadow @Final protected ClientLevel level;
    @Shadow protected double x;
    @Shadow protected double y;
    @Shadow protected double z;

    @Inject(method = "move", at = @At("TAIL"))
    private void snappy_blocks$offCeiling(double x, double y, double z, CallbackInfo ci) {
        if (!stoppedByCollision || yd <= 0 || !((Object) this instanceof Chip || Cubes.draws(this))) return;
        stoppedByCollision = false;
        yd = 0;
    }

//? if >=26.1 {
    @ModifyReturnValue(method = "getLightCoords", at = @At("RETURN"))
//?} else {
    /*@ModifyReturnValue(method = "getLightColor", at = @At("RETURN"))
*///?}
    private int snappy_blocks$notBlack(int light, float partialTick) {
        // 0 is no light at all: only then is the cell worth a look
        if (light != 0 || !Config.get().enabled) return light;
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!level.getBlockState(pos).canOcclude()) return light;
        int block = Hidden.openLight(at -> level.getBrightness(LightLayer.BLOCK, at), false, pos, 0);
        int sky = Hidden.openLight(at -> level.getBrightness(LightLayer.SKY, at), true, pos, 0);
        Probe.relit++;
//? if >=26.1 {
        return LightCoordsUtil.pack(block, sky);
//?} else {
        /*return LightTexture.pack(block, sky);
*///?}
    }
}
