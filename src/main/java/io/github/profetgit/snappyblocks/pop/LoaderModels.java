package io.github.profetgit.snappyblocks.pop;

//? if <1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.profetgit.snappyblocks.SnappyBlocks;
import java.lang.reflect.Method;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

// What Forge and NeoForge add to a block model: its own data (a connected-texture model reads the blocks round it into
// it; without it the block draws unconnected, GitHub #74) and the layers it draws in. Asked reflectively, so this source
// builds on every loader.
final class LoaderModels {
    private static Method modelData, modelTypes, levelData, dataManager, batched;
    private static Object empty;
    private static boolean tried;

    private LoaderModels() {}

    private static void find() {
        tried = true;
        for (String name : new String[] {"net.neoforged.neoforge.client.model.data.ModelData", "net.minecraftforge.client.model.data.ModelData"}) {
            try {
                Class<?> data = Class.forName(name);
                Method types = BakedModel.class.getMethod("getRenderTypes", BlockState.class, RandomSource.class, data);
                Method own = BakedModel.class.getMethod("getModelData", BlockAndTintGetter.class, BlockPos.class, BlockState.class, data);
                Method draw = BlockRenderDispatcher.class.getMethod("renderBatched", BlockState.class, BlockPos.class,
                    BlockAndTintGetter.class, PoseStack.class, VertexConsumer.class, boolean.class, RandomSource.class, data, RenderType.class);
                // what a block entity gave the model: NeoForge asks the level, Forge its model data manager
                try {
                    levelData = BlockAndTintGetter.class.getMethod("getModelData", BlockPos.class);
                } catch (NoSuchMethodException forge) {
                    dataManager = ClientLevel.class.getMethod("getModelDataManager");
                }
                empty = data.getField("EMPTY").get(null);
                modelTypes = types;
                modelData = own;
                batched = draw;
                return;
            } catch (ClassNotFoundException absent) {
                // not this loader
            } catch (Exception e) {
                off(e);
                return;
            }
        }
    }

    private static void off(Exception e) {
        batched = null;
        SnappyBlocks.LOG.warn("Snappy Blocks: can't use model data, connected-texture blocks may show unconnected ({})", e.toString());
    }

    // the data the chunk mesh would hand this block's model; null on Fabric
    static Object data(BakedModel model, BlockAndTintGetter view, ClientLevel level, BlockPos pos, BlockState state) {
        if (!tried) find();
        if (batched == null) return null;
        try {
            Object stored;
            if (levelData != null) stored = levelData.invoke(level, pos);
            else {
                Object manager = dataManager.invoke(level);
                stored = manager == null ? null : manager.getClass().getMethod("getAt", BlockPos.class).invoke(manager, pos);
            }
            return modelData.invoke(model, view, pos, state, stored == null ? empty : stored);
        } catch (Exception e) {
            off(e);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    static Iterable<RenderType> layers(BakedModel model, BlockState state, RandomSource random, Object data) {
        try {
            return (Iterable<RenderType>) modelTypes.invoke(model, state, random, data);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void draw(BlockRenderDispatcher renderer, BlockState state, BlockPos pos, BlockAndTintGetter view, PoseStack ps,
                     VertexConsumer buffer, boolean cull, RandomSource random, Object data, RenderType layer) {
        try {
            batched.invoke(renderer, state, pos, view, ps, buffer, cull, random, data, layer);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
*///?}
