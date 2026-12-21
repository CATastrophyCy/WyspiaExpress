package org.cat.express.wyspiaexpress.client.block;

import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.index.WatheBlocks;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.event.client.player.ClientPickBlockApplyCallback;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockRenderView;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameEntity;
import org.cat.express.wyspiaexpress.block.FrameItem;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.joml.Vector3f;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class FrameModel extends ForwardingBakedModel {
    private static final Identifier MODEL = Identifier.of(WyspiaExpress.MOD_ID, "block/frame");

    private FrameModel(BakedModel wrapped) {
        super(wrapped);
    }

    private static final ConcurrentHashMap<BlockState, VoxelShape> ornaments = new ConcurrentHashMap<>();

    public static void init() {
        BlockEntityRendererFactories.register(FrameBlocks.doorType, FrameDoorRenderer::new);
        ClientPickBlockApplyCallback.EVENT.register((player, hit, stack) -> {
            if (hit instanceof BlockHitResult blockHit && stack.getItem() instanceof FrameItem) {
                var state = player.getWorld().getBlockState(blockHit.getBlockPos());
                if (FrameBlocks.isVent(state)) stack.set(DataComponentTypes.BLOCK_STATE, FrameItem.VENT_STATE);
            }
            return stack;
        });
        FrameParts.ornamentOutline = FrameModel::mountedOrnament;
        for (var block : Registries.BLOCK) {
            if (FrameBlocks.isFrame(block)) {
                BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getCutout());
            }
        }
        ModelLoadingPlugin.register(plugin -> {
            ornaments.clear();
            plugin.modifyModelAfterBake().register((model, context) ->
                    MODEL.equals(context.resourceId()) ? new FrameModel(model) : model);
        });
    }

    @Override public boolean isVanillaAdapter() { return false; }

    @Override
    public void emitBlockQuads(BlockRenderView world, BlockState state, BlockPos pos, Supplier<Random> random, RenderContext context) {
        Object data = world.getBlockEntityRenderData(FrameEntity.base(state, pos));
        FrameParts frame = data instanceof FrameParts parts ? parts : FrameParts.BLANK;
        draw(world, state, pos, random, context.getEmitter(), frame.material(), false);
        for (var part : frame.parts().values()) {
            draw(world, part.block(), pos, random, context.getEmitter(), part.material(), true);
        }
    }

    private void draw(BlockRenderView world, BlockState state, BlockPos pos, Supplier<Random> random,
                      QuadEmitter emitter, BlockState material, boolean mounted) {
        var models = MinecraftClient.getInstance().getBlockRenderManager();
        boolean ornament = state.getBlock() instanceof OrnamentBlock;
        boolean ladder = state.getBlock() instanceof LadderBlock;
        if (ornament && material.isAir()) material = Blocks.IRON_BLOCK.getDefaultState();
        var model = material.isAir() ? wrapped : models.getModel(material);
        VoxelShape shape;
        if (ornament) {
            shape = mounted ? mountedOrnament(state) : ornamentShape(state);
        } else if (ladder) {
            var facing = state.get(Properties.HORIZONTAL_FACING);
            shape = FrameParts.ladderShape(facing.getOpposite());
            if (!mounted) shape = shape.offset(-facing.getOffsetX() / 16d, 0, -facing.getOffsetZ() / 16d);
        } else {
            shape = state.getOutlineShape(world, pos);
        }
        for (Direction face : Direction.values()) {
            if (ornament && face != state.get(Properties.FACING)) continue;
            Sprite sprite = model.getParticleSprite();
            if (ladder && material.isAir()) sprite = models.getModel(WatheBlocks.STAINLESS_STEEL_LADDER.getDefaultState()).getParticleSprite();
            int color = -1;
            if (!material.isAir()) {
                var quads = model.getQuads(material, face, random.get());
                if (!quads.isEmpty()) {
                    var quad = quads.getFirst();
                    sprite = quad.getSprite();
                    if (quad.hasColor()) {
                        color = MinecraftClient.getInstance().getBlockColors().getColor(material, world, pos, quad.getColorIndex()) | 0xff000000;
                    }
                }
            }
            shape.forEachBox(new Face(emitter, face, sprite, color, material.isAir() && !ladder)::box);
        }
    }

    private record Face(QuadEmitter emitter, Direction face, Sprite sprite, int color, boolean empty) {
        void box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
            float x = (float) minX, y = (float) minY, z = (float) minZ;
            float X = (float) maxX, Y = (float) maxY, Z = (float) maxZ;
            switch (face) {
                case NORTH -> emitter.square(face, 1-X, y, 1-x, Y, z);
                case SOUTH -> emitter.square(face, x, y, X, Y, 1-Z);
                case EAST -> emitter.square(face, 1-Z, y, 1-z, Y, 1-X);
                case WEST -> emitter.square(face, z, y, Z, Y, x);
                case UP -> emitter.square(face, x, 1-Z, X, 1-z, 1-Y);
                case DOWN -> emitter.square(face, x, z, X, Z, y);
            }
            if (empty) emitter.uvUnitSquare();
            emitter.spriteBake(sprite, empty ? QuadEmitter.BAKE_NORMALIZED : QuadEmitter.BAKE_LOCK_UV);
            emitter.color(color, color, color, color).emit();
        }
    }

    private static VoxelShape mountedOrnament(BlockState state) {
        Direction face = state.get(Properties.FACING);
        return ornamentShape(state).offset(face.getOffsetX() / 16d, face.getOffsetY() / 16d, face.getOffsetZ() / 16d);
    }

    private static VoxelShape ornamentShape(BlockState state) {
        return ornaments.computeIfAbsent(state, key -> {
            var gold = WatheBlocks.GOLD_ORNAMENT.getStateWithProperties(key);
            var model = MinecraftClient.getInstance().getBlockRenderManager().getModel(gold);
            for (var quad : model.getQuads(gold, null, Random.create(0))) {
                if (quad.getFace() == key.get(Properties.FACING)) return ornamentMask(quad);
            }
            return VoxelShapes.empty();
        });
    }

    private static VoxelShape ornamentMask(BakedQuad quad) {
        Sprite mask = quad.getSprite();
        var image = mask.getContents();
        int[] vertices = quad.getVertexData();
        int stride = vertices.length / 4;
        Vector3f[] corners = new Vector3f[4];
        for (int i = 0; i < vertices.length; i += stride) {
            boolean right = Float.intBitsToFloat(vertices[i + 4]) > (mask.getMinU() + mask.getMaxU()) / 2;
            boolean bottom = Float.intBitsToFloat(vertices[i + 5]) > (mask.getMinV() + mask.getMaxV()) / 2;
            int corner = (right ? 2 : 0) + (bottom ? 1 : 0);
            corners[corner] = new Vector3f(Float.intBitsToFloat(vertices[i]), Float.intBitsToFloat(vertices[i+1]), Float.intBitsToFloat(vertices[i+2]));
        }
        if (corners[0] == null || corners[1] == null || corners[2] == null) return VoxelShapes.empty();
        Vector3f origin = corners[0];
        Vector3f across = corners[2].sub(origin);
        Vector3f down = corners[1].sub(origin);
        VoxelShape shape = VoxelShapes.empty();
        var normal = quad.getFace().getUnitVector().mul(1 / 64f);
        // Draw the opaque runs of Wathe’s ornament with the chosen material.
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth();) {
                if (image.isPixelTransparent(0, x, y)) { x++; continue; }
                int start = x++;
                while (x < image.getWidth() && !image.isPixelTransparent(0, x, y)) x++;
                var a = new Vector3f(origin).fma((float) start / image.getWidth(), across).fma((float) y / image.getHeight(), down);
                var b = new Vector3f(origin).fma((float) x / image.getWidth(), across).fma((float) (y + 1) / image.getHeight(), down).add(normal);
                shape = VoxelShapes.union(shape, VoxelShapes.cuboid(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
                        Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z)));
            }
        }
        return shape;
    }
}
