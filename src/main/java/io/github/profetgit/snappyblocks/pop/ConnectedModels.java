package io.github.profetgit.snappyblocks.pop;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.2 {
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
//?} else {
/*import net.minecraft.client.resources.model.BakedModel;
*///?}

/**
 * Whether a block's model is another mod's: Continuity, Fusion and Better Grass look at the neighbouring blocks to pick
 * a texture, so the copy of such a block must see the real ones around it (a turning copy otherwise sees open air on
 * every side and shows the texture of a lone block).
 */
final class ConnectedModels {
    private ConnectedModels() {}

    static boolean of(BlockState state) {
        try {
//? if >=1.21.2 {
            BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
//?} else {
/*            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
*///?}
            return model != null && !model.getClass().getName().startsWith("net.minecraft.");
        } catch (Throwable t) {
            return false;
        }
    }
}
