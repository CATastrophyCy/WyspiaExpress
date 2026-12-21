package org.cat.express.wyspiaexpress.client.block;

import dev.doctor4t.wathe.block_entity.SmallDoorBlockEntity;
import dev.doctor4t.wathe.client.render.block_entity.SmallDoorBlockEntityRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameEntrance;
import org.cat.express.wyspiaexpress.block.FrameParts;

public class FrameDoorRenderer extends SmallDoorBlockEntityRenderer {
    private final BlockRenderManager models;

    public FrameDoorRenderer(BlockEntityRendererFactory.Context context) {
        super(Identifier.of("wyspiaexpress", "textures/block/frame.png"), context);
        models = context.getRenderManager();
    }

    @Override
    public void render(SmallDoorBlockEntity door, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light, int overlay) {
        var state = door.getCachedState();
        if (state.getBlock() instanceof FrameEntrance) return;
        setAngles(door, door.getAge() + tickDelta);
        double slide = getPart().getChild("Door").pivotX / 16d;
        var side = door.getFacing().rotateYClockwise();
        double offset = FrameBlocks.TrainDoor.offset(state);
        boolean x = door.getFacing().getAxis() == Direction.Axis.X;
        var material = ((FrameParts) door.getRenderData()).material();
        if (material.isAir()) material = FrameBlocks.fullFrame.getDefaultState();

        matrices.push();
        matrices.translate(side.getOffsetX() * slide + (x ? 7 / 16d + offset : 0), 0,
                side.getOffsetZ() * slide + (x ? 0 : 7 / 16d + offset));
        matrices.scale(x ? 0.125f : 1, 1, x ? 1 : 0.125f);
        models.renderBlockAsEntity(material, matrices, consumers, light, overlay);
        matrices.translate(0, 1, 0);
        models.renderBlockAsEntity(material, matrices, consumers, light, overlay);
        matrices.pop();
    }

    @Override
    public boolean rendersOutsideBoundingBox(SmallDoorBlockEntity door) {
        return true;
    }
}
