package io.github.profetgit.snappyblocks.pop;

import io.github.profetgit.snappyblocks.RenderPass;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.joml.Matrix3fc;
//? if >=26.1 {
import net.minecraft.world.level.CardinalLighting;
//?}
//? if >=1.21.2 {
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.world.level.block.Blocks;
//?} else {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.profetgit.snappyblocks.SnappyBlocks;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.lighting.LevelLightEngine;
*///?}

/**
 * The copy's view of the world: the block itself, and the real level around it. Vanilla's moving block sees only air
 * around it (no ambient occlusion from neighbours); with the real neighbours the copy is lit exactly like the chunk
 * mesh that takes over from it, so the hand-off shows no shading step.
 */
//? if >=1.21.2 {
public final class PopRenderState extends MovingBlockRenderState {
    public ClientLevel level;
    /** Off the grid: no neighbour hides a side or shades it, and every side takes the brightest light round the spot. */
    public boolean loose;
    /** The copy turns, so a side against a neighbour can show: it is drawn (1.21.2+ copies cull none) and lit. */
    public boolean allSides;
    // each side's shade while the copy is turned (index = Direction ordinal)
    private final float[] shades = new float[6];
    private boolean turned;

    /** The animation's turn of the copy ({@code normals}; null = none): each side takes the shade of where it now faces. */
    public void turn(Matrix3fc normals) {
//? if >=26.1 {
        CardinalLighting world = level.cardinalLighting();
        turned = Shades.turned(normals, d -> world.byFace(d), shades);
        this.cardinalLighting = turned ? new CardinalLighting(shades[0], shades[1], shades[2], shades[3], shades[4], shades[5]) : world;
//?} else {
/*        turned = Shades.turned(normals, d -> level.getShade(d, true), shades);
*///?}
    }
//? if <26.1 {
/*
    @Override
    public float getShade(Direction direction, boolean shade) {
        return turned && shade ? shades[direction.ordinal()] : level.getShade(direction, shade);
    }
*///?}

    public void init(ClientLevel level, BlockPos pos, BlockState state) {
        this.level = level;
        this.loose = false;
        this.allSides = false;
        this.blockPos = pos;
        this.randomSeedPos = pos;
        this.blockState = state;
        this.biome = level.getBiome(pos);
        this.cardinalLighting = level.cardinalLighting();
        this.lightEngine = level.getLightEngine();
    }

    public void state(BlockState state) {
        this.blockState = state;
    }

    private PopRenderState open;

    public boolean hidesNeighbours() {
        return loose || allSides;
    }

    // the same copy with every neighbour as it is, for a model that picks its picture from them (Surroundings)
    public PopRenderState unhidden() {
        if (open == null) open = new PopRenderState();
        open.init(level, blockPos, blockState);
        return open;
    }

    private static int looseLight(ClientLevel level, BlockPos pos, LightLayer layer) {
        int light = level.getBrightness(layer, pos);
        for (Direction d : Direction.values()) light = Math.max(light, level.getBrightness(layer, pos.relative(d)));
        return light;
    }

    // an opaque face neighbour of a turning copy: the side turned out from under it reads that cell as open air (the
    // neighbour's own light is none and it would shade the side), while the sides in view at rest never look into it
    private boolean uncovered(ClientLevel level, BlockPos at, BlockPos p) {
        return allSides && p.distManhattan(at) == 1 && level.getBlockState(p).canOcclude();
    }

    /** With the pose at the block's corner. */
    public void draw(RenderPass pass) {
        (pass.order == 0 ? pass.collector : pass.collector.order(pass.order)).submitMovingBlock(pass.ps, this, 0);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (pos.equals(this.blockPos)) return this.blockState;
        return loose || uncovered(level, this.blockPos, pos) ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return loose || uncovered(level, this.blockPos, pos) ? looseLight(level, this.blockPos, layer) : super.getBrightness(layer, pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight() {
        return level.getHeight();
    }

    @Override
    public int getMinY() {
        return level.getMinY();
    }
}
//?} else {
/*public final class PopRenderState {
    private static final RandomSource RANDOM = RandomSource.create();
    public ClientLevel level;
    private BlockPos pos;
    private BlockState blockState;
    // off the grid: no neighbour hides a side or shades it, and every side takes the brightest light round the spot
    public boolean loose;
    // The copy turns, so a side against a neighbour can show: every side is drawn, shaded and tinted as in place.
    public boolean allSides;
    private final float[] shades = new float[6];
    private boolean turned;

    // each side takes the shade of where the turned copy now faces (null = not turned)
    public void turn(Matrix3fc normals) {
        turned = Shades.turned(normals, d -> level.getShade(d, true), shades);
    }

    public void init(ClientLevel level, BlockPos pos, BlockState state) {
        this.level = level;
        this.loose = false;
        this.allSides = false;
        this.pos = pos;
        this.blockState = state;
    }

    public void state(BlockState state) {
        this.blockState = state;
    }

    private static int looseLight(ClientLevel level, BlockPos pos, LightLayer layer) {
        int light = level.getBrightness(layer, pos);
        for (Direction d : Direction.values()) light = Math.max(light, level.getBrightness(layer, pos.relative(d)));
        return light;
    }

    // an opaque face neighbour of a turning copy: the side turned out from under it reads that cell as open air (the
    // neighbour's own light is none and it would shade the side), while the sides in view at rest never look into it
    private boolean uncovered(ClientLevel level, BlockPos at, BlockPos p) {
        return allSides && p.distManhattan(at) == 1 && level.getBlockState(p).canOcclude();
    }

    // the piston's moving-block path: the real level around the block gives the chunk mesh's own light and shading
    public void draw(RenderPass pass) {
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        BlockAndTintGetter view = loose || allSides ? new View(false) : level;
        boolean composed = composed(blockState);
        long seed = blockState.getSeed(pos);
        // Forge and NeoForge: with the model's own data, in each layer it draws in, as the chunk mesh does
        BakedModel model = renderer.getBlockModel(blockState);
        Object data = composed ? null : LoaderModels.data(model, new View(true), level, pos, blockState);
        if (data != null) {
            RANDOM.setSeed(seed);
            for (RenderType layer : LoaderModels.layers(model, blockState, RANDOM, data)) {
                RenderType into = layer == RenderType.translucent() ? RenderType.translucentMovingBlock() : layer;
                VertexConsumer buffer = begin(pass, into);
                RANDOM.setSeed(seed);
                LoaderModels.draw(renderer, blockState, pos, view, pass.ps, AoConsumer.wrap(buffer), !allSides, RANDOM, data, layer);
                end(pass, into, buffer);
            }
            return;
        }
        RANDOM.setSeed(seed);
        RenderType type = layer(blockState, RANDOM);
        // every quad goes into this one buffer, also the see-through overlays a connected-texture model keeps in a
        // layer of their own: the solid shader would show their empty pixels black
        if (type == RenderType.solid() && composed) type = RenderType.cutoutMipped();
        if (type == RenderType.translucent()) type = RenderType.translucentMovingBlock();
        VertexConsumer buffer = begin(pass, type);
        RANDOM.setSeed(seed);
        if (composed && (loose || allSides)) {
            renderer.getModelRenderer().tesselateBlock(view, Surroundings.real(BakedModel.class, model, view, new View(true)), blockState, pos,
                pass.ps, AoConsumer.wrap(buffer), !allSides, RANDOM, seed, OverlayTexture.NO_OVERLAY);
        } else {
            renderer.renderBatched(blockState, pos, view, pass.ps, AoConsumer.wrap(buffer), !allSides, RANDOM);
        }
        end(pass, type, buffer);
    }

    private VertexConsumer begin(RenderPass pass, RenderType type) {
        VertexConsumer buffer = pass.buffers.getBuffer(type);
        ShaderPack.tagging(blockState, pos);
        ShaderPack.tag(buffer);
        return buffer;
    }

    private static void end(RenderPass pass, RenderType type, VertexConsumer buffer) {
        ShaderPack.untag(buffer);
        ShaderPack.tagging(null, null);
        pass.used(type);
    }

    private final class View implements BlockAndTintGetter {
        // every neighbour as it is: what a model picks its picture from, not what the renderer lights and culls with
        private final boolean real;

        View(boolean real) {
            this.real = real;
        }

        public BlockState getBlockState(BlockPos p) {
            if (p.equals(pos)) return blockState;
            return !real && (loose || uncovered(level, pos, p)) ? Blocks.AIR.defaultBlockState() : level.getBlockState(p);
        }

        public FluidState getFluidState(BlockPos p) {
            return getBlockState(p).getFluidState();
        }

        public BlockEntity getBlockEntity(BlockPos p) {
            return null;
        }

        public int getBrightness(LightLayer layer, BlockPos p) {
            return !real && (loose || uncovered(level, pos, p)) ? looseLight(level, pos, layer) : level.getBrightness(layer, p);
        }

        public float getShade(Direction direction, boolean shade) {
            return turned && shade ? shades[direction.ordinal()] : level.getShade(direction, shade);
        }

        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        public int getBlockTint(BlockPos p, ColorResolver color) {
            return level.getBlockTint(p, color);
        }

        public int getHeight() {
            return level.getHeight();
        }

        public int getMinBuildHeight() {
            return level.getMinBuildHeight();
        }
    }

    private static Class<?> fabricModel;
    private static MethodHandle vanillaAdapter;
    private static boolean fabricTried;

    // whether the model composes its own quads through the Fabric rendering API (Continuity, also under Sinytra Connector)
    private static boolean composed(BlockState state) {
        if (!fabricTried) {
            fabricTried = true;
            try {
                fabricModel = Class.forName("net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel");
                vanillaAdapter = MethodHandles.publicLookup().findVirtual(fabricModel, "isVanillaAdapter", MethodType.methodType(boolean.class));
            } catch (ClassNotFoundException absent) {
                // no Fabric rendering API
            } catch (Throwable t) {
                SnappyBlocks.LOG.warn("Snappy Blocks: can't ask the Fabric rendering API about block models ({})", t.toString());
            }
        }
        if (vanillaAdapter == null) return false;
        try {
            Object model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            return fabricModel.isInstance(model) && !(boolean) vanillaAdapter.invoke(model);
        } catch (Throwable t) {
            vanillaAdapter = null;
            SnappyBlocks.LOG.warn("Snappy Blocks: can't ask the Fabric rendering API about block models ({})", t.toString());
            return false;
        }
    }

    // Forge and NeoForge models can name their own layer (model JSON "render_type": "cutout"), which ItemBlockRenderTypes
    // doesn't know: modded plants then came out solid (their transparent pixels as planes). Ask the model, reflectively,
    // so this source builds on every loader.
    private static MethodHandle modelTypes, setContains;
    private static Object emptyData;
    private static boolean tried;

    public static RenderType layer(BlockState state, RandomSource random) {
        RenderType vanilla = ItemBlockRenderTypes.getChunkRenderType(state);
        if (!tried) {
            tried = true;
            for (String name : new String[] {"net.neoforged.neoforge.client.model.data.ModelData", "net.minecraftforge.client.model.data.ModelData"}) {
                try {
                    Class<?> data = Class.forName(name);
                    Method m = BakedModel.class.getMethod("getRenderTypes", BlockState.class, RandomSource.class, data);
                    emptyData = data.getField("EMPTY").get(null);
                    modelTypes = MethodHandles.publicLookup().unreflect(m);
                    setContains = MethodHandles.publicLookup().findVirtual(m.getReturnType(), "contains", MethodType.methodType(boolean.class, RenderType.class));
                    break;
                } catch (ClassNotFoundException absent) {
                    // not this loader
                } catch (Throwable t) {
                    modelTypes = null;
                    SnappyBlocks.LOG.warn("Snappy Blocks: can't read model render types, copies use the vanilla layer ({})", t.toString());
                    break;
                }
            }
        }
        if (modelTypes == null) return vanilla;
        try {
            Object set = modelTypes.invoke(Minecraft.getInstance().getBlockRenderer().getBlockModel(state), state, random, emptyData);
            for (RenderType t : new RenderType[] {RenderType.translucent(), RenderType.cutout(), RenderType.cutoutMipped()}) {
                if ((boolean) setContains.invoke(set, t)) return t;
            }
        } catch (Throwable t) {
            modelTypes = null;
            SnappyBlocks.LOG.warn("Snappy Blocks: can't read model render types, copies use the vanilla layer ({})", t.toString());
        }
        return vanilla;
    }
}
*///?}
