package org.cat.express.wyspiaexpress.block;

import net.minecraft.block.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

public final class FrameEntrance extends FrameBlocks.TrainDoor {
    public static final DirectionProperty ENTRANCE = DirectionProperty.of("entrance");

    FrameEntrance(boolean locked) {
        super(locked);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(ENTRANCE);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(ENTRANCE, ctx.getSide().getOpposite());
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        // Entrances occupy a single cell, including floor and ceiling hatches.
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return state;
    }

    public static boolean hasPanel(BlockState state, Direction side, int panels) {
        return side == state.get(ENTRANCE) ? !state.get(OPEN) : (panels & (1 << side.getId())) != 0;
    }

    private static final VoxelShape[] SIDES = new VoxelShape[64];
    private static final VoxelShape[] RIMS = new VoxelShape[6];
    static {
        SIDES[0] = VoxelShapes.empty();
        for (Direction side : Direction.values()) {
            int bit = 1 << side.getId();
            var panel = FrameParts.box(side, 0, 0, 16, 16, 0, 1);
            for (int i = 0; i < bit; i++) SIDES[i | bit] = VoxelShapes.union(SIDES[i], panel);
            RIMS[side.getId()] = VoxelShapes.union(FrameParts.box(side, 0, 0, 1, 16, 0, 1),
                    FrameParts.box(side, 15, 0, 16, 16, 0, 1),
                    FrameParts.box(side, 1, 0, 15, 1, 0, 1),
                    FrameParts.box(side, 1, 15, 15, 16, 0, 1));
        }
    }

    private static VoxelShape shape(BlockState state, BlockView world, BlockPos pos, boolean outline) {
        int panels = world.getBlockEntityRenderData(pos) instanceof FrameParts data ? data.panels() : 0;
        int face = state.get(ENTRANCE).getId();
        if (!state.get(OPEN)) return SIDES[panels | (1 << face)];
        return outline ? VoxelShapes.union(SIDES[panels], RIMS[face]) : SIDES[panels];
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return FrameParts.outline(shape(state, world, pos, true), world, pos, context);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape(state, world, pos, false);
    }

    @Override
    protected VoxelShape getRaycastShape(BlockState state, BlockView world, BlockPos pos) {
        return VoxelShapes.empty();
    }
}
