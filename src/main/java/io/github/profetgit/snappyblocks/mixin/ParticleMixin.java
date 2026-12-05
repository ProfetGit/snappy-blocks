package io.github.profetgit.snappyblocks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.Probe;
import io.github.profetgit.snappyblocks.burst.Chip;
import io.github.profetgit.snappyblocks.burst.Cubes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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
        Probe.relit++;
        return snappy_blocks$airRound(pos);
    }

    // The game's own lookup, so lights other mods add (a belt lantern) count. Corners too: a cell where a wall meets a
    // ceiling touches open air only diagonally. Block light sits in the low half of the packed value, sky in the high.
    @Unique
    private int snappy_blocks$airRound(BlockPos pos) {
        int block = 0, sky = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    at.setWithOffset(pos, dx, dy, dz);
                    if (level.getBlockState(at).canOcclude()) continue;
//? if >=26.2 {
                    int near = net.minecraft.util.LightCoordsUtil.getLightCoords(level, at);
//?} else if >=26.1 {
                    /*int near = net.minecraft.client.renderer.LevelRenderer.getLightCoords(level, at);
*///?} else {
                    /*int near = net.minecraft.client.renderer.LevelRenderer.getLightColor(level, at);
*///?}
                    block = Math.max(block, near & 0xFFFF);
                    sky = Math.max(sky, near & 0xFFFF0000);
                }
            }
        }
        return sky | block;
    }
}
