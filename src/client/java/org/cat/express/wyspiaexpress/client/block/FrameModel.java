package org.cat.express.wyspiaexpress.client.block;

import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.index.WatheBlocks;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.event.client.player.ClientPickBlockApplyCallback;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.ModelHelper;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelVariant;
import net.minecraft.client.render.model.json.WeightedUnbakedModel;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.AffineTransformation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockRenderView;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameEntity;
import org.cat.express.wyspiaexpress.block.FrameEntrance;
import org.cat.express.wyspiaexpress.block.FrameItem;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.cat.express.wyspiaexpress.block.FrameStyle;
import org.cat.express.wyspiaexpress.block.OrnamentDesign;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Draws every frame block: which parts it has, and with which material. The boxes come from {@link FrameShapes} and are drawn by {@link FramePainter}. */
public final class FrameModel extends ForwardingBakedModel {
    private static final int VENT_TINT = 0xffffa070;
    private static final Identifier MODEL = Identifier.of(WyspiaExpress.MOD_ID, "block/frame");

    private static FrameModel blockModel;

    private final Sprite plain, vent;
    private final BakedModel cover = new Variant((painter, frame, state) -> FrameShapes.cover(state, painter.shape(frame, state, blank(state))),
            (state, world, pos) -> state.get(FrameEntrance.ENTRANCE).getAxis());

    private FrameModel(BakedModel wrapped, Function<SpriteIdentifier, Sprite> sprites) {
        super(wrapped);
        plain = sprites.apply(new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MODEL));
        vent = sprites.apply(new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, MODEL.withSuffixedPath("_vent")));
    }

    private static boolean isFrameModel(ModelModifier.AfterBake.Context context) {
        var item = context.topLevelId();
        return MODEL.equals(context.resourceId()) || item != null && item.variant().equals("inventory")
                && Registries.ITEM.get(item.id()) instanceof FrameItem;
    }

    public static void init() {
        BlockEntityRendererFactories.register(FrameBlocks.doorType, FrameDoorRenderer::new);
        ClientPickBlockApplyCallback.EVENT.register((player, hit, stack) -> {
            if (hit instanceof BlockHitResult blockHit && stack.getItem() instanceof FrameItem) {
                var state = player.getWorld().getBlockState(blockHit.getBlockPos());
                var picked = stack.getOrDefault(DataComponentTypes.BLOCK_STATE, BlockStateComponent.DEFAULT);
                if (FrameBlocks.isVent(state)) picked = picked.with(FrameBlocks.VENT, true);
                for (var look : List.of(FrameStyle.STYLE, OrnamentDesign.DESIGN)) {
                    if (state.contains(look) && state.get(look) != state.getBlock().getDefaultState().get(look)) picked = picked.with(look, state);
                }
                if (!picked.isEmpty()) stack.set(DataComponentTypes.BLOCK_STATE, picked);
            }
            return stack;
        });
        FrameParts.ornamentOutline = OrnamentShapes::mounted;
        for (var block : Registries.BLOCK) {
            if (FrameBlocks.isFrame(block)) {
                BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getCutout());
            }
        }
        PreparableModelLoadingPlugin.register(FrameShapes::read, (pictures, plugin) -> {
            FrameShapes.use(pictures);
            OrnamentShapes.clear();
            FrameParts.clearOutlines();
            // Every state of every frame block is drawn by the one frame model, so none of them needs a block state file.
            var model = new WeightedUnbakedModel(List.of(new ModelVariant(MODEL, AffineTransformation.identity(), false, 1)));
            for (var block : Registries.BLOCK) {
                if (FrameBlocks.isFrame(block)) plugin.registerBlockStateResolver(block, context ->
                        block.getStateManager().getStates().forEach(state -> context.setModel(state, model)));
            }
            plugin.modifyModelAfterBake().register((baked, context) -> {
                if (baked == null || !isFrameModel(context)) return baked;
                var frame = new FrameModel(baked, context.textureGetter());
                if (MODEL.equals(context.resourceId())) blockModel = frame;
                return frame;
            });
        });
    }

    @Override public boolean isVanillaAdapter() { return false; }

    /** The moving part of entrances and hatches. */
    static BakedModel cover() { return blockModel.cover; }

    /** A door that has moved to the given side, into the space of the next block. */
    static BakedModel sliding(Direction side, double distance) {
        return blockModel.new Variant((painter, frame, state) -> {
            var paint = painter.shape(frame, state, blockModel.blank(state));
            boolean blank = frame.material().isAir();
            FrameShapes.draw(state, painter.world(), painter.pos(), paint.map(out -> cut(out, side, distance, blank)));
        }, FrameShapes::thinAxis);
    }

    /**
     * A door on the edge of its block has the same surface as the wall it slides into, which would flicker.
     * So the part inside the wall is drawn slightly thinner. An empty frame has a border that can't be cut, so all of it is.
     */
    private static VoxelShapes.BoxConsumer cut(VoxelShapes.BoxConsumer out, Direction side, double distance, boolean blank) {
        boolean alongX = side.getAxis() == Direction.Axis.X, up = side.getDirection() == Direction.AxisDirection.POSITIVE;
        double edge = up ? 1 - distance : distance;
        return (x, y, z, X, Y, Z) -> {
            double start = alongX ? x : z, end = alongX ? X : Z;
            double middle = blank ? (up ? start : end) : MathHelper.clamp(edge, start, end);
            double open = up ? start : middle, openEnd = up ? middle : end;
            double hidden = up ? middle : start, hiddenEnd = up ? end : middle;
            double gap = blank ? 0.0005 : 0.003;
            if (openEnd > open) {
                if (alongX) out.consume(open, y, z, openEnd, Y, Z);
                else out.consume(x, y, open, X, Y, openEnd);
            }
            if (hiddenEnd > hidden) {
                if (alongX) out.consume(hidden, y, z + gap, hiddenEnd, Y, Z - gap);
                else out.consume(x + gap, y, hidden, X - gap, Y, hiddenEnd);
            }
        };
    }

    private interface Drawing {
        void draw(FramePainter painter, FrameParts frame, BlockState state);
    }

    private interface WallAxis {
        Direction.Axis get(BlockState state, BlockRenderView world, BlockPos pos);
    }

    /** A part of a block that {@link FrameDoorRenderer} moves. */
    private class Variant extends ForwardingBakedModel {
        private final Drawing drawing;
        private final WallAxis wallAxis;

        Variant(Drawing drawing, WallAxis wallAxis) {
            wrapped = FrameModel.this;
            this.drawing = drawing;
            this.wallAxis = wallAxis;
        }

        @Override
        public void emitBlockQuads(BlockRenderView world, BlockState state, BlockPos pos, Supplier<Random> random, RenderContext context) {
            drawing.draw(new FramePainter(world, pos, random, context, wallAxis.get(state, world, pos)), data(world, state, pos), state);
        }
    }

    private static FrameParts data(BlockRenderView world, BlockState state, BlockPos pos) {
        return world.getBlockEntityRenderData(FrameEntity.base(state, pos)) instanceof FrameParts parts ? parts : FrameParts.BLANK;
    }

    private Sprite blank(BlockState state) { return FrameBlocks.isVent(state) ? vent : plain; }

    @Override
    public void emitBlockQuads(BlockRenderView world, BlockState state, BlockPos pos, Supplier<Random> random, RenderContext context) {
        var frame = data(world, state, pos);
        boolean isDoor = state.contains(FrameStyle.STYLE) && !(state.getBlock() instanceof FrameEntrance);
        var painter = new FramePainter(world, pos, random, context, isDoor ? FrameShapes.thinAxis(state, world, pos) : null);
        if (state.getBlock() instanceof FrameBlocks.Corner corner) {
            // Neighbouring pieces with the same material are drawn as one, so empty ones look like a single frame.
            int left = corner.eighths(state);
            while (left != 0) {
                var material = frame.piece(Integer.numberOfTrailingZeros(left));
                int same = 0;
                for (int i = 0; i < 8; i++) if ((left & 1 << i) != 0 && frame.piece(i) == material) same |= 1 << i;
                FrameBlocks.Corner.shape(same).forEachBox(painter.with(material, blank(state)));
                left &= ~same;
            }
        } else if (state.getBlock() instanceof OrnamentBlock) {
            drawPart(painter, new FrameParts.Part(state, frame.material()), OrnamentShapes.of(state));
        } else if (state.getBlock() instanceof LadderBlock) {
            var facing = state.get(Properties.HORIZONTAL_FACING);
            drawPart(painter, new FrameParts.Part(state, frame.material()),
                    FrameParts.ladderShape(facing.getOpposite()).offset(-facing.getOffsetX() / 16d, 0, -facing.getOffsetZ() / 16d));
        } else {
            FrameShapes.draw(state, world, pos, painter.shape(frame, state, blank(state)));
        }
        frame.forEachPart(state, world, pos, (part, shape) -> drawPart(painter, part, shape));
    }

    private static void drawPart(FramePainter painter, FrameParts.Part part, VoxelShape shape) {
        var material = part.material();
        if (part.block().getBlock() instanceof OrnamentBlock) {
            if (material.isAir()) material = Blocks.IRON_BLOCK.getDefaultState();
            shape.forEachBox(painter.with(material, null, part.block().get(Properties.FACING)));
        } else if (material.isAir()) {
            var steel = MinecraftClient.getInstance().getBlockRenderManager()
                    .getModel(WatheBlocks.STAINLESS_STEEL_LADDER.getDefaultState()).getParticleSprite();
            var emitter = painter.emitter();
            shape.forEachBox((x, y, z, X, Y, Z) -> {
                for (Direction face : Direction.values()) new FramePainter.Face(emitter, face, steel, -1, FramePainter.Fill.TEXTURE, false, null).box(x, y, z, X, Y, Z);
            });
        } else {
            shape.forEachBox(painter.with(material, null));
        }
    }

    /** Whether the frame has glass that needs a render layer of its own. */
    static boolean hasTranslucentGlass(BlockRenderView world, BlockState state, BlockPos pos) {
        return state.contains(FrameStyle.STYLE) && state.get(FrameStyle.STYLE).holdsGlass() && FramePainter.isTranslucent(data(world, state, pos).glass());
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<Random> random, RenderContext context) {
        boolean isVent = FrameItem.isVent(stack);
        var emitter = context.getEmitter();
        for (int i = 0; i <= ModelHelper.NULL_FACE_ID; i++) {
            for (var quad : wrapped.getQuads(null, ModelHelper.faceFromIndex(i), random.get())) {
                if (quad.getSprite() == plain) {
                    var bounds = bounds(quad);
                    new FramePainter.Face(emitter, quad.getFace(), isVent ? vent : plain, -1, FramePainter.Fill.FRAME, false, null)
                            .box(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ);
                } else {
                    emitter.fromVanilla(quad, emitter.material(), null);
                    if (isVent) emitter.color(VENT_TINT, VENT_TINT, VENT_TINT, VENT_TINT);
                    emitter.emit();
                }
            }
        }
    }

    private static Box bounds(BakedQuad quad) {
        int[] data = quad.getVertexData();
        Box bounds = null;
        for (int i = 0; i < data.length; i += data.length / 4) {
            var corner = new Vec3d(Float.intBitsToFloat(data[i]), Float.intBitsToFloat(data[i + 1]), Float.intBitsToFloat(data[i + 2]));
            bounds = bounds == null ? new Box(corner, corner) : bounds.union(new Box(corner, corner));
        }
        return bounds;
    }
}
