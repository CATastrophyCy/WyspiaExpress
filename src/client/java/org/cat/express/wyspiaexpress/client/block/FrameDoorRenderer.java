package org.cat.express.wyspiaexpress.client.block;

import dev.doctor4t.wathe.block_entity.SmallDoorBlockEntity;
import dev.doctor4t.wathe.client.render.block_entity.SmallDoorBlockEntityRenderer;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import org.cat.express.wyspiaexpress.block.FrameEntrance;
import org.joml.Quaternionf;

import java.util.function.Supplier;

/** Moves the block model along with Wathe's door animation: doors slide, entrances and hatches swing on their hinge. */
public class FrameDoorRenderer extends SmallDoorBlockEntityRenderer {
    private static final float SLIDE = 14;
    // A cover turns around the middle of its own thickness, so it ends up flat against the hinge side.
    private static final float PIVOT = 0.5f - 1.5f / 16;

    private final BlockRenderManager models;
    private final Random random = Random.create();

    public FrameDoorRenderer(BlockEntityRendererFactory.Context context) {
        super(Identifier.of("wyspiaexpress", "textures/block/frame.png"), context);
        models = context.getRenderManager();
    }

    @Override
    public void render(SmallDoorBlockEntity door, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light, int overlay) {
        var state = door.getCachedState();
        if (door.getWorld() == null) return;
        setAngles(door, door.getAge() + tickDelta);
        float slide = getPart().getChild("Door").pivotX;

        matrices.push();
        if (state.getBlock() instanceof FrameEntrance) {
            swing(state, matrices, slide / SLIDE);
            draw(FrameModel.cover(), door, state, door.getPos(), matrices, consumers, overlay);
        } else {
            slide(door, state, matrices, consumers, overlay, slide / 16);
        }
        matrices.pop();
    }

    private void draw(BakedModel model, SmallDoorBlockEntity door, BlockState state, BlockPos pos, MatrixStack matrices,
                      VertexConsumerProvider consumers, int overlay) {
        models.getModelRenderer().render(door.getWorld(), new Layer(model, false), state, pos, matrices,
                consumers.getBuffer(RenderLayers.getMovingBlockLayer(state)), false, random, state.getRenderingSeed(pos), overlay);
        if (!FrameModel.hasTranslucentGlass(door.getWorld(), state, pos)) return;
        models.getModelRenderer().render(door.getWorld(), new Layer(model, true), state, pos, matrices,
                consumers.getBuffer(RenderLayer.getTranslucentMovingBlock()), false, random, state.getRenderingSeed(pos), overlay);
    }

    /** Only the translucent part of a model, or only the rest. A block entity has to draw each of them with its own buffer. */
    private static class Layer extends ForwardingBakedModel {
        private final boolean translucent;

        Layer(BakedModel model, boolean translucent) {
            wrapped = model;
            this.translucent = translucent;
        }

        @Override
        public void emitBlockQuads(BlockRenderView world, BlockState state, BlockPos pos, Supplier<Random> random, RenderContext context) {
            context.pushTransform(quad -> (quad.material().blendMode() == BlendMode.TRANSLUCENT) == translucent);
            super.emitBlockQuads(world, state, pos, random, context);
            context.popTransform();
        }
    }

    private static void swing(BlockState state, MatrixStack matrices, float progress) {
        var hinge = FrameEntrance.hinge(state).getUnitVector();
        var face = state.get(FrameEntrance.ENTRANCE).getUnitVector();
        float x = 0.5f + PIVOT * (hinge.x + face.x), y = 0.5f + PIVOT * (hinge.y + face.y), z = 0.5f + PIVOT * (hinge.z + face.z);
        var axis = hinge.cross(face);
        matrices.translate(x, y, z);
        matrices.multiply(new Quaternionf().rotationAxis(progress * (float) Math.PI / 2, axis));
        matrices.translate(-x, -y, -z);
    }

    private void slide(SmallDoorBlockEntity door, BlockState state, MatrixStack matrices, VertexConsumerProvider consumers,
                       int overlay, double slide) {
        var side = door.getFacing().rotateYClockwise();
        matrices.translate(side.getOffsetX() * slide, 0, side.getOffsetZ() * slide);
        var pos = door.getPos();
        var model = slide > 0 ? FrameModel.sliding(side, slide) : models.getModel(state);
        for (var half : new DoubleBlockHalf[]{DoubleBlockHalf.LOWER, DoubleBlockHalf.UPPER}) {
            var part = state.with(Properties.DOUBLE_BLOCK_HALF, half);
            draw(model, door, part, pos, matrices, consumers, overlay);
            matrices.translate(0, 1, 0);
            pos = pos.up();
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox(SmallDoorBlockEntity door) {
        return true;
    }
}
