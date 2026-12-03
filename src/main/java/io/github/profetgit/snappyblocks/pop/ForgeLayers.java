package io.github.profetgit.snappyblocks.pop;

//? if forge && >=1.21.2 && <26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;

// 1.21.11 Forge draws a moving block in the layer ItemBlockRenderTypes names for it, not the one its model asks for (model JSON
// "render_type": "cutout"), so modded plants came out solid. The copy is drawn layer by layer, as the chunk mesh is.
public final class ForgeLayers {
    private static final RandomSource RANDOM = RandomSource.create();

    private ForgeLayers() {}

    public static boolean draw(ModelBlockRenderer renderer, PopRenderState level, BlockState state, BlockPos pos, PoseStack ps, MultiBufferSource buffers,
                               boolean cull, int overlay) {
        BlockStateModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        ModelData data = model.getModelData(level, pos, state, ModelData.EMPTY);
        long seed = state.getSeed(level.randomSeedPos);
        RANDOM.setSeed(seed);
        List<BlockModelPart> parts = new ArrayList<>();
        for (ChunkSectionLayer layer : model.getRenderTypes(state, RANDOM, data)) {
            RANDOM.setSeed(seed);
            model.collectParts(RANDOM, parts, data, layer);
            renderer.tesselateBlock(level, parts, state, pos, ps, AoConsumer.wrap(buffers.getBuffer(RenderTypeHelper.getMovingBlockRenderType(layer))), cull, overlay);
            parts.clear();
        }
        return true;
    }
}
*///?} else if >=1.21.2 && <26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

// Only Forge needs its own layers (above): the other loaders' moving-block draw already picks the model's.
public final class ForgeLayers {
    private ForgeLayers() {}

    public static boolean draw(ModelBlockRenderer renderer, PopRenderState level, BlockState state, BlockPos pos, PoseStack ps, MultiBufferSource buffers,
                               boolean cull, int overlay) {
        return false;
    }
}
*///?}
