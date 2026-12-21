package org.cat.express.wyspiaexpress.block;

import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.block.property.OrnamentShape;
import dev.doctor4t.wathe.util.BlockUtils;
import net.minecraft.block.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

public record FrameParts(BlockState material, int panels, Map<Direction, Part> parts) {
    public record Part(BlockState block, BlockState material) {}
    static final BlockState EMPTY = Blocks.AIR.getDefaultState();
    public static final FrameParts BLANK = new FrameParts(EMPTY, 0, Map.of());
    public static Function<BlockState, VoxelShape> ornamentOutline = state -> VoxelShapes.empty();

    static boolean supports(BlockState state) {
        return state.getBlock() instanceof FrameBlocks.Panel || state.getBlock() instanceof FrameEntrance;
    }

    public static BlockState ladder(LivingEntity entity) {
        if (!supports(entity.getBlockStateAtPos())) return null;
        if (entity.getWorld().getBlockEntityRenderData(entity.getBlockPos()) instanceof FrameParts data) {
            BlockState ladder = null;
            for (Part part : data.parts.values()) {
                if (part.block.getBlock() instanceof LadderBlock) {
                    ladder = part.block;
                    if (FrameBlocks.isVent(ladder)) break;
                }
            }
            return ladder;
        }
        return null;
    }

    static Direction side(BlockHitResult hit) {
        Direction face = hit.getSide();
        var offset = hit.getPos().subtract(hit.getBlockPos().toCenterPos());
        return offset.dotProduct(Vec3d.of(face.getVector())) > 0 ? face : face.getOpposite();
    }

    static double depth(BlockHitResult hit, Direction side) {
        var offset = hit.getPos().subtract(hit.getBlockPos().toCenterPos());
        return 8 - 16 * offset.dotProduct(Vec3d.of(side.getVector()));
    }

    FrameParts withPart(Direction side, Part part) {
        var updated = new EnumMap<Direction, Part>(Direction.class);
        updated.putAll(parts);
        if (part == null) updated.remove(side);
        else updated.put(side, part);
        return new FrameParts(material, panels, Map.copyOf(updated));
    }

    FrameParts attach(BlockState state, BlockHitResult hit, BlockState next) {
        Direction side = side(hit);
        if (state.getBlock() instanceof FrameEntrance) {
            if (side == state.get(FrameEntrance.ENTRANCE) || !FrameEntrance.hasPanel(state, side, panels)) return this;
        } else if (!MultifaceGrowthBlock.hasDirection(state, side)) return this;
        var old = parts.get(side);
        Direction facing = side.getOpposite();
        var block = next.getBlock();
        if (block instanceof LadderBlock) {
            if (old != null || side.getAxis().isVertical()) return this;
            next = next.with(Properties.HORIZONTAL_FACING, facing);
        } else {
            if (old != null && (!old.block.isOf(block) || FrameBlocks.isVent(old.block) != FrameBlocks.isVent(next))) return this;
            var point = BlockUtils.get2DHit(hit.getPos(), hit.getBlockPos(), facing);
            float x = point.x - 0.5f, y = point.y - 0.5f;
            OrnamentShape shape = Math.max(Math.abs(x), Math.abs(y)) < 0.125 ? OrnamentShape.CENTER
                    : Math.abs(x) > Math.abs(y) ? (x < 0 ? OrnamentShape.LEFT : OrnamentShape.RIGHT)
                    : (y < 0 ? OrnamentShape.BOTTOM : OrnamentShape.TOP);
            if (old != null) shape = old.block.get(OrnamentBlock.SHAPE).with(shape);
            next = next.with(Properties.FACING, facing).with(OrnamentBlock.SHAPE, shape);
            if (old != null && next == old.block) return this;
        }
        return withPart(side, new Part(next, old == null ? EMPTY : old.material));
    }

    void write(NbtCompound tag) {
        tag.put("FrameMaterial", NbtHelper.fromBlockState(material));
        if (panels != 0) tag.putInt("Panels", panels);
        parts.forEach((side, part) -> {
            var entry = new NbtCompound();
            entry.put("Block", NbtHelper.fromBlockState(part.block));
            entry.put("Material", NbtHelper.fromBlockState(part.material));
            tag.put(side.asString(), entry);
        });
    }

    public static void upgradeVent(NbtCompound state) {
        String name = state.getString("Name");
        if (!name.startsWith("wyspiaexpress:vent_frame")) return;
        state.putString("Name", name.replace("wyspiaexpress:vent_", "wyspiaexpress:"));
        var properties = state.getCompound("Properties");
        properties.putString("vent", "true");
        state.put("Properties", properties);
    }

    static FrameParts read(NbtCompound tag) {
        var registry = Registries.BLOCK.getReadOnlyWrapper();
        var parts = new EnumMap<Direction, Part>(Direction.class);
        for (Direction side : Direction.values()) {
            if (!tag.contains(side.asString())) continue;
            var entry = tag.getCompound(side.asString());
            upgradeVent(entry.getCompound("Block"));
            var block = NbtHelper.toBlockState(registry, entry.getCompound("Block"));
            if (block.getBlock() instanceof LadderBlock || block.getBlock() instanceof OrnamentBlock) {
                parts.put(side, new Part(block, NbtHelper.toBlockState(registry, entry.getCompound("Material"))));
            }
        }
        return new FrameParts(NbtHelper.toBlockState(registry, tag.getCompound("FrameMaterial")),
                tag.getInt("Panels") & 63, Map.copyOf(parts));
    }

    static VoxelShape outline(VoxelShape shape, BlockView world, BlockPos pos, ShapeContext context) {
        if (context == ShapeContext.absent() || !(world.getBlockEntityRenderData(pos) instanceof FrameParts data)) return shape;
        for (var entry : data.parts.entrySet()) {
            var block = entry.getValue().block;
            var part = block.getBlock() instanceof LadderBlock ? ladderShape(entry.getKey()) : ornamentOutline.apply(block);
            shape = VoxelShapes.union(shape, part);
        }
        return shape;
    }

    private static final Map<Direction, VoxelShape> LADDERS = new EnumMap<>(Direction.class);
    static {
        for (Direction side : Direction.Type.HORIZONTAL) LADDERS.put(side, createLadder(side));
    }

    public static VoxelShape ladderShape(Direction side) {
        return LADDERS.get(side);
    }

    private static VoxelShape createLadder(Direction side) {
        var shape = VoxelShapes.union(box(side, 1, 0, 3, 16, 1, 2), box(side, 13, 0, 15, 16, 1, 2));
        for (int y = 1; y < 16; y += 4) shape = VoxelShapes.union(shape, box(side, 3, y, 13, y + 2, 1, 2));
        return shape;
    }

    static VoxelShape box(Direction side, int left, int bottom, int right, int top, int near, int far) {
        return switch (side) {
            case NORTH -> Block.createCuboidShape(left, bottom, near, right, top, far);
            case SOUTH -> Block.createCuboidShape(left, bottom, 16 - far, right, top, 16 - near);
            case WEST -> Block.createCuboidShape(near, bottom, left, far, top, right);
            case EAST -> Block.createCuboidShape(16 - far, bottom, left, 16 - near, top, right);
            case DOWN -> Block.createCuboidShape(left, near, bottom, right, far, top);
            case UP -> Block.createCuboidShape(left, 16 - far, bottom, right, 16 - near, top);
        };
    }
}
