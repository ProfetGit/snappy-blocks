package io.github.profetgit.snappyblocks.pop;

//? if >=26.2 {
import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.RandomSource;

/** A model of one part (Timber's narrowed log); a top-level class because Mixin's anonymous classes fail to load on NeoForge. */
public final class ThinModel implements BlockStateModel {
    private final BlockStateModelPart core;
    private final BlockStateModel whole;

    public ThinModel(BlockStateModelPart core, BlockStateModel whole) {
        this.core = core;
        this.whole = whole;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
        output.add(core);
    }

    @Override
    public Material.Baked particleMaterial() {
        return whole.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return whole.materialFlags();
    }
}
//?} else {
/*final class ThinModel {
}
*///?}
