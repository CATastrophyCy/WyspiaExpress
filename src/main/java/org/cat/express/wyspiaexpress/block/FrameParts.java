package org.cat.express.wyspiaexpress.block;

import dev.doctor4t.wathe.block.GlassPanelBlock;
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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * What a frame block holds besides its block state.
 *
 * @param material the applied block, or the first one if the pieces differ
 * @param pieces   one material per eighth of the block for corners and small cubes; empty when they all use {@code material}
 * @param panels   extra side panels of an entrance, one bit per direction
 * @param parts    ladders and ornaments on the inside of a panel, by the side that panel is on
 * @param outer    ladders and ornaments on any other full face, by the direction they face
 * @param glass    the glass a player put in the openings of a door or cover
 */
public record FrameParts(BlockState material, List<BlockState> pieces, int panels,
                         Map<Direction, Part> parts, Map<Direction, Part> outer, BlockState glass) {
    public record Part(BlockState block, BlockState material) {
        boolean isLadder() { return block.getBlock() instanceof LadderBlock; }

        Direction facing() { return block.get(isLadder() ? Properties.HORIZONTAL_FACING : Properties.FACING); }
    }

    /** Where a ladder or ornament is mounted, see {@link #parts} and {@link #outer}. */
    record Mount(Direction side, boolean outside) {}

    static final BlockState EMPTY = Blocks.AIR.getDefaultState();
    public static final FrameParts BLANK = new FrameParts(EMPTY, List.of(), 0, Map.of(), Map.of(), EMPTY);
    public static Function<BlockState, VoxelShape> ornamentOutline = state -> VoxelShapes.empty();
    private static final double PIXEL = 1 / 16d;

    /** Panels are thin enough to hold parts on the inside, within their own block space. */
    static boolean isPanel(BlockState state) {
        return state.getBlock() instanceof FrameBlocks.Panel || state.getBlock() instanceof FrameEntrance;
    }

    /** The applied block, for sounds and particles, or the frame itself if it is empty. */
    public static BlockState texture(BlockView world, BlockPos pos, BlockState state) {
        return FrameBlocks.isFrame(state.getBlock())
                && world.getBlockEntityRenderData(FrameEntity.base(state, pos)) instanceof FrameParts frame
                && !frame.material.isAir() ? frame.material : state;
    }

    // Mounting

    /** How far a side's flat outer surface is from the opposite side of the block space, or NaN if nothing can be mounted on it. */
    private static double surface(BlockState state, BlockView world, BlockPos pos, Direction side) {
        var block = state.getBlock();
        VoxelShape shape;
        if (block instanceof FrameEntrance) {
            if (side == state.get(FrameEntrance.ENTRANCE)) return Double.NaN;
            shape = FrameEntrance.sidePanels(world, pos);
        } else {
            if (state.contains(Properties.OPEN) || block instanceof LadderBlock || block instanceof OrnamentBlock) return Double.NaN;
            shape = state.getOutlineShape(world, pos);
        }
        boolean positive = side.getDirection() == Direction.AxisDirection.POSITIVE;
        double surface = 0, area = 0;
        for (Box box : shape.getBoundingBoxes()) {
            double end = positive ? box.getMax(side.getAxis()) : 1 - box.getMin(side.getAxis());
            if (end > surface + 1e-4) {
                surface = end;
                area = 0;
            }
            if (end > surface - 1e-4) {
                area += box.getLengthX() * box.getLengthY() * box.getLengthZ()
                        / (box.getMax(side.getAxis()) - box.getMin(side.getAxis()));
            }
        }
        return area > 0.999 && (surface > 0.999 || !isPanel(state)) ? surface : Double.NaN;
    }

    static Direction side(BlockHitResult hit) {
        Direction face = hit.getSide();
        return height(hit, face) > 0.5 ? face : face.getOpposite();
    }

    private static double height(BlockHitResult hit, Direction side) {
        return 0.5 + hit.getPos().subtract(hit.getBlockPos().toCenterPos()).dotProduct(Vec3d.of(side.getVector()));
    }

    /** The place on the clicked surface for a new ladder or ornament, or null. */
    Mount mount(BlockState state, BlockView world, BlockHitResult hit) {
        Direction side = side(hit), face = hit.getSide();
        if (isPanel(state) && side != face) {
            boolean solid = state.getBlock() instanceof FrameEntrance
                    ? side != state.get(FrameEntrance.ENTRANCE) && FrameEntrance.hasPanel(state, side, panels)
                    : MultifaceGrowthBlock.hasDirection(state, side);
            return solid ? new Mount(side, false) : null;
        }
        return Math.abs(surface(state, world, hit.getBlockPos(), face) - height(hit, face)) < 0.01 ? new Mount(face, true) : null;
    }

    /** The mounted ladder or ornament that was clicked, or null. */
    Mount partAt(BlockState state, BlockView world, BlockHitResult hit) {
        for (Direction side : outer.keySet()) {
            if (height(hit, side) > surface(state, world, hit.getBlockPos(), side) + 1e-4) return new Mount(side, true);
        }
        Direction side = side(hit);
        return parts.containsKey(side) && 1 - height(hit, side) > PIXEL + 1e-4 ? new Mount(side, false) : null;
    }

    Part part(Mount mount) {
        return mount == null ? null : (mount.outside ? outer : parts).get(mount.side);
    }

    FrameParts withPart(Mount mount, Part part) {
        var updated = new EnumMap<Direction, Part>(Direction.class);
        updated.putAll(mount.outside ? outer : parts);
        if (part == null) updated.remove(mount.side);
        else updated.put(mount.side, part);
        return mount.outside ? new FrameParts(material, pieces, panels, parts, Map.copyOf(updated), glass)
                : new FrameParts(material, pieces, panels, Map.copyOf(updated), outer, glass);
    }

    FrameParts withMaterial(BlockState material) {
        return new FrameParts(material, List.of(), panels, parts, outer, glass);
    }

    FrameParts withGlass(BlockState glass) {
        return new FrameParts(material, pieces, panels, parts, outer, glass);
    }

    static boolean isGlass(Block block) {
        return block instanceof TransparentBlock && !(block instanceof GrateBlock) || block instanceof StainedGlassPaneBlock
                || block == Blocks.GLASS_PANE || block instanceof GlassPanelBlock;
    }

    FrameParts withPanel(Direction side) {
        return new FrameParts(material, pieces, panels | (1 << side.getId()), parts, outer, glass);
    }

    /** Adds a ladder or ornament. Returns the same object if the place is taken. */
    FrameParts attach(Mount mount, BlockHitResult hit, BlockState next) {
        var old = part(mount);
        Direction facing = mount.outside ? mount.side : mount.side.getOpposite();
        var block = next.getBlock();
        if (block instanceof LadderBlock) {
            if (old != null || facing.getAxis().isVertical()) return this;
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
        return withPart(mount, new Part(next, old == null ? EMPTY : old.material));
    }

    /** Parts that have lost the surface they were mounted on. */
    List<Mount> loose(BlockState state, BlockView world, BlockPos pos) {
        return outer.keySet().stream().filter(side -> Double.isNaN(surface(state, world, pos, side)))
                .map(side -> new Mount(side, true)).toList();
    }

    /** Visits every mounted part with the shape it has in the world. */
    public void forEachPart(BlockState state, BlockView world, BlockPos pos, BiConsumer<Part, VoxelShape> action) {
        parts.values().forEach(part -> action.accept(part, shape(part, PIXEL)));
        outer.forEach((side, part) -> {
            double surface = surface(state, world, pos, side);
            if (!Double.isNaN(surface)) action.accept(part, shape(part, surface));
        });
    }

    private static VoxelShape shape(Part part, double surface) {
        Direction facing = part.facing();
        var shape = part.isLadder() ? ladderShape(facing.getOpposite()) : ornamentOutline.apply(part.block);
        double out = surface - PIXEL;
        return out == 0 ? shape : shape.offset(facing.getOffsetX() * out, facing.getOffsetY() * out, facing.getOffsetZ() * out);
    }

    // Climbing

    /** The mounted ladder the entity can climb, or null. */
    public static BlockState ladder(LivingEntity entity) {
        var world = entity.getWorld();
        var pos = entity.getBlockPos();
        var state = world.getBlockState(pos);
        var ladder = ladder(world, pos, state);
        // Like a vanilla trapdoor, an open hatch continues the ladder below it.
        if (ladder == null && state.getBlock() instanceof FrameEntrance && state.get(FrameEntrance.OPEN)
                && state.get(FrameEntrance.ENTRANCE).getAxis().isVertical()) {
            var below = world.getBlockState(pos.down());
            ladder = below.getBlock() instanceof LadderBlock ? below : ladder(world, pos.down(), below);
        }
        return ladder;
    }

    private static BlockState ladder(World world, BlockPos pos, BlockState state) {
        BlockState ladder = null;
        if (FrameBlocks.isFrame(state.getBlock()) && world.getBlockEntityRenderData(pos) instanceof FrameParts data) {
            for (Part part : data.parts.values()) ladder = better(ladder, part);
            for (var entry : data.outer.entrySet()) {
                if (surface(state, world, pos, entry.getKey()) < 0.999) ladder = better(ladder, entry.getValue());
            }
        }
        // Ladders on the outside of a neighbouring block stick into this one.
        for (Direction facing : Direction.Type.HORIZONTAL) {
            var neighbor = pos.offset(facing, -1);
            var behind = world.getBlockState(neighbor);
            if (FrameBlocks.isFrame(behind.getBlock()) && world.getBlockEntityRenderData(neighbor) instanceof FrameParts data
                    && data.outer.containsKey(facing) && surface(behind, world, neighbor, facing) > 0.999) {
                ladder = better(ladder, data.outer.get(facing));
            }
        }
        return ladder;
    }

    private static BlockState better(BlockState ladder, Part part) {
        return part.isLadder() && (ladder == null || FrameBlocks.isVent(part.block)) ? part.block : ladder;
    }

    // Pieces of corners and small cubes

    public BlockState piece(int index) {
        return pieces.isEmpty() ? material : pieces.get(index);
    }

    /** Sets the material of the pieces in {@code mask}. {@code present} has a bit for every piece the block has. */
    FrameParts withPieces(int mask, BlockState texture, int present) {
        var updated = new ArrayList<BlockState>();
        BlockState first = EMPTY;
        boolean same = true;
        BlockState any = null;
        for (int i = 0; i < 8; i++) {
            int bit = 1 << i;
            var piece = (present & bit) == 0 ? EMPTY : (mask & bit) != 0 ? texture : piece(i);
            updated.add(piece);
            if ((present & bit) == 0) continue;
            if (first.isAir()) first = piece;
            if (any != null && any != piece) same = false;
            any = piece;
        }
        return new FrameParts(first, same ? List.of() : List.copyOf(updated), panels, parts, outer, glass);
    }

    // Saving

    void write(NbtCompound tag) {
        tag.put("FrameMaterial", NbtHelper.fromBlockState(material));
        if (panels != 0) tag.putInt("Panels", panels);
        if (!glass.isAir()) tag.put("Glass", NbtHelper.fromBlockState(glass));
        if (!pieces.isEmpty()) {
            var list = new NbtCompound();
            for (int i = 0; i < 8; i++) if (!pieces.get(i).isAir()) list.put("" + i, NbtHelper.fromBlockState(pieces.get(i)));
            tag.put("Pieces", list);
        }
        writeParts(tag, parts);
        if (!outer.isEmpty()) {
            var outside = new NbtCompound();
            writeParts(outside, outer);
            tag.put("Outer", outside);
        }
    }

    private static void writeParts(NbtCompound tag, Map<Direction, Part> parts) {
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
        List<BlockState> pieces = List.of();
        if (tag.contains("Pieces")) {
            var list = tag.getCompound("Pieces");
            pieces = new ArrayList<>();
            for (int i = 0; i < 8; i++) pieces.add(readState(list.getCompound("" + i)));
            pieces = List.copyOf(pieces);
        }
        return new FrameParts(readState(tag.getCompound("FrameMaterial")), pieces, tag.getInt("Panels") & 63,
                readParts(tag), readParts(tag.getCompound("Outer")), readState(tag.getCompound("Glass")));
    }

    private static BlockState readState(NbtCompound tag) {
        return NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), tag);
    }

    private static Map<Direction, Part> readParts(NbtCompound tag) {
        var parts = new EnumMap<Direction, Part>(Direction.class);
        for (Direction side : Direction.values()) {
            if (!tag.contains(side.asString())) continue;
            var entry = tag.getCompound(side.asString());
            upgradeVent(entry.getCompound("Block"));
            var block = readState(entry.getCompound("Block"));
            if (block.getBlock() instanceof LadderBlock || block.getBlock() instanceof OrnamentBlock) {
                parts.put(side, new Part(block, readState(entry.getCompound("Material"))));
            }
        }
        return Map.copyOf(parts);
    }

    // Shapes

    /** Adds the mounted parts to a frame's outline. */
    static VoxelShape outline(VoxelShape shape, BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (context == ShapeContext.absent() || !(world.getBlockEntityRenderData(pos) instanceof FrameParts data)
                || data.parts.isEmpty() && data.outer.isEmpty()) return shape;
        return OUTLINES.computeIfAbsent(data, key -> new ConcurrentHashMap<>()).computeIfAbsent(shape, base -> {
            var joined = new VoxelShape[]{base};
            data.forEachPart(state, world, pos, (part, added) -> joined[0] = VoxelShapes.union(joined[0], added));
            return joined[0];
        });
    }

    // Joining ornament outlines is slow, and every raycast that passes the block asks for the result.
    private static final Map<FrameParts, Map<VoxelShape, VoxelShape>> OUTLINES = Collections.synchronizedMap(new WeakHashMap<>());

    public static void clearOutlines() { OUTLINES.clear(); }

    public List<VoxelShape> ventLadders(BlockView world, BlockPos pos) {
        if (parts.isEmpty() && outer.isEmpty()) return List.of();
        var ladders = new ArrayList<VoxelShape>();
        forEachPart(world.getBlockState(pos), world, pos, (part, shape) -> {
            if (part.isLadder() && FrameBlocks.isVent(part.block)) ladders.add(shape);
        });
        return ladders;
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
