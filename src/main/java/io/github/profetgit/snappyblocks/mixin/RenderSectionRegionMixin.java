package io.github.profetgit.snappyblocks.mixin;

import io.github.profetgit.snappyblocks.pop.Hidden;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
//? if <26.1 {
/*import net.minecraft.world.level.BlockAndTintGetter;
*///?}
import io.github.profetgit.snappyblocks.pop.HiddenRegion;
import it.unimi.dsi.fastutil.longs.LongSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
//? if >=1.21 {
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
//?} else {
/*import net.minecraft.client.renderer.chunk.RenderChunkRegion;
*///?}

/**
 * The hidden positions a mesh region was created with. The region itself still reads every block as it is, so the
 * neighbours' ambient occlusion already includes a hidden block (its contact shadow appears when it is placed, not at
 * the hand-off); SectionCompilerMixin and ModelBlockRendererMixin leave out only its own geometry and the culling
 * against it.
 */
//? if >=1.21 {
@Mixin(RenderSectionRegion.class)
//?} else {
/*@Mixin(RenderChunkRegion.class)
*///?}
//? if >=26.1 {
public abstract class RenderSectionRegionMixin implements HiddenRegion {
//?} else {
/*// naming the interface lets the remapper rename the getBrightness override below
public abstract class RenderSectionRegionMixin implements HiddenRegion, BlockAndTintGetter {
*///?}
    @Unique
    private LongSet snappy_blocks$hidden;

    @Override
    public void snappy_blocks$setHidden(LongSet hidden) {
        snappy_blocks$hidden = hidden;
    }

    @Override
    public boolean snappy_blocks$hides(long pos) {
        LongSet h = snappy_blocks$hidden;
        return h != null && h.contains(pos);
    }

    /** The region's light (an interface default it doesn't override): a hidden cell is lit like the air it looks like. */
    public int getBrightness(LightLayer layer, BlockPos pos) {
//? if >=26.1 {
        var engine = ((RenderSectionRegion) (Object) this).getLightEngine();
//?} else {
        /*var engine = getLightEngine();
*///?}
        var stored = engine.getLayerListener(layer);
        int own = stored.getLightValue(pos);
        return snappy_blocks$hides(pos.asLong()) ? Hidden.openLight(stored::getLightValue, layer == LightLayer.SKY, pos, own) : own;
    }
}
