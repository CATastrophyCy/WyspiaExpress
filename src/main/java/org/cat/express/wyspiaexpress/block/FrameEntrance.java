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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A lockable vent cover that takes one block and swings into it when opened. An entrance is a thin panel in a fixed rim.
 * A hatch is placed like a trapdoor, is as thick as one and stays solid while open.
 */
public final class FrameEntrance extends FrameBlocks.TrainDoor {
    public static final DirectionProperty ENTRANCE = DirectionProperty.of("entrance");
    private static final int CLOSED = 0, OPEN_SOLID = 1, OPEN_OUTLINE = 2;

    public final boolean hatch;
    private final Map<Integer, VoxelShape> shapes = new ConcurrentHashMap<>();

    FrameEntrance(boolean locked, boolean hatch) {
        super(locked);
        this.hatch = hatch;
        if (hatch) setDefaultState(getDefaultState().with(FrameStyle.STYLE, FrameStyle.SLATTED));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(ENTRANCE);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        var side = ctx.getSide();
        var hit = ctx.getHitPos().subtract(ctx.getBlockPos().toCenterPos());
        var entrance = side.getOpposite();
        var hinge = ctx.getHorizontalPlayerFacing();
        if (side.getAxis().isHorizontal()) {
            hinge = entrance;
            double across = side.getAxis() == Direction.Axis.X ? hit.z : hit.x;
            if (hatch && Math.abs(hit.y) > 0.25) {
                entrance = hit.y > 0 ? Direction.UP : Direction.DOWN;
            } else if (Math.abs(across) > 0.25) {
                hinge = Direction.from(entrance.rotateYClockwise().getAxis(),
                        across > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
            }
        }
        return getDefaultState().with(ENTRANCE, entrance).with(FACING, hinge);
    }

    /** The side the cover is hinged on, and lies against while open. */
    public static Direction hinge(BlockState state) {
        var hinge = state.get(FACING);
        return hinge.getAxis() == state.get(ENTRANCE).getAxis() ? Direction.UP : hinge;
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
    static {
        SIDES[0] = VoxelShapes.empty();
        for (Direction side : Direction.values()) {
            int bit = 1 << side.getId();
            var panel = FrameParts.box(side, 0, 0, 16, 16, 0, 1);
            for (int i = 0; i < bit; i++) SIDES[i | bit] = VoxelShapes.union(SIDES[i], panel);
        }
    }

    private static int panels(BlockView world, BlockPos pos) {
        return world.getBlockEntityRenderData(pos) instanceof FrameParts data ? data.panels() : 0;
    }

    public static VoxelShape sidePanels(BlockView world, BlockPos pos) {
        return SIDES[panels(world, pos)];
    }

    private VoxelShape shape(BlockState state, BlockView world, BlockPos pos, boolean outline) {
        int panels = panels(world, pos);
        Direction face = state.get(ENTRANCE), hinge = hinge(state);
        int kind = !state.get(OPEN) ? CLOSED : outline ? OPEN_OUTLINE : OPEN_SOLID;
        return shapes.computeIfAbsent(panels | face.getId() << 6 | hinge.getId() << 9 | kind << 12, key -> {
            VoxelShape cover;
            if (kind == CLOSED) cover = FrameParts.box(face, 0, 0, 16, 16, 0, hatch ? 3 : 1);
            else if (hatch) cover = FrameParts.box(hinge, 0, 0, 16, 16, 0, 3);
            else if (kind == OPEN_SOLID) cover = VoxelShapes.empty();
            else cover = VoxelShapes.union(FrameParts.box(face, 0, 0, 1, 16, 0, 1),
                        FrameParts.box(face, 15, 0, 16, 16, 0, 1),
                        FrameParts.box(face, 1, 0, 15, 1, 0, 1),
                        FrameParts.box(face, 1, 15, 15, 16, 0, 1),
                        FrameParts.box(hinge, 1, 1, 15, 15, 1, 3));
            return VoxelShapes.union(SIDES[panels], cover);
        });
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return FrameParts.outline(shape(state, world, pos, true), state, world, pos, context);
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
