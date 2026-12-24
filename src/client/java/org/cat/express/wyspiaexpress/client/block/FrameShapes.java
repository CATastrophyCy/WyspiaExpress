package org.cat.express.wyspiaexpress.client.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.resource.ResourceManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShapes.BoxConsumer;
import net.minecraft.world.BlockView;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.block.FrameBlocks;
import org.cat.express.wyspiaexpress.block.FrameEntrance;
import org.cat.express.wyspiaexpress.block.FrameStyle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.UnaryOperator;

import static org.cat.express.wyspiaexpress.block.FrameStyle.*;

/** Puts the pictures of doors, trapdoors, entrances and hatches in the world. Add a style to {@link FrameStyle} and a picture for a new one. */
final class FrameShapes {
    private FrameShapes() {}

    /**
     * Where the boxes of a shape go.
     *
     * @param grooves drawn darker, because faces that point the same way would otherwise look equally bright
     * @param glass   the thin panes that fill the openings
     */
    record Paint(BoxConsumer solid, BoxConsumer grooves, BoxConsumer glass) {
        Paint map(UnaryOperator<BoxConsumer> change) {
            return new Paint(change.apply(solid), change.apply(grooves), change.apply(glass));
        }
    }

    private static final String FOLDER = "frame_shapes/", SUFFIX = ".txt";

    // By folder and style: the two halves of each door from the bottom up, and each cover.
    private static volatile Map<String, List<ShapePicture>> pictures = Map.of();

    /** Reads the pictures when resources load. */
    static CompletableFuture<Map<String, List<ShapePicture>>> read(ResourceManager resources, Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            var read = new HashMap<String, List<ShapePicture>>();
            for (var folder : List.of("door", "cover")) {
                for (var style : FrameStyle.values()) {
                    var name = folder + "/" + style.asString();
                    resources.getResource(Identifier.of(WyspiaExpress.MOD_ID, FOLDER + name + SUFFIX)).ifPresent(file -> {
                        try (var reader = file.getReader()) {
                            read.put(name, ShapePicture.read(name, reader.lines().toList(), folder.equals("door") ? 2 : 1));
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
                }
            }
            return read;
        }, executor);
    }

    static void use(Map<String, List<ShapePicture>> read) { pictures = read; }

    private static ShapePicture picture(String folder, FrameStyle style, int block) {
        var found = pictures.get(folder + "/" + style.asString());
        // A command can set a style that belongs to the other kind of block.
        return (found == null ? pictures.get(folder + "/" + FLAT.asString()) : found).get(block);
    }

    /** Draws what the block model shows: everything except the moving cover of an entrance. */
    static void draw(BlockState state, BlockView world, BlockPos pos, Paint paint) {
        var block = state.getBlock();
        if (block instanceof FrameEntrance entrance) {
            FrameEntrance.sidePanels(world, pos).forEachBox(paint.solid);
            if (!entrance.hatch) rim(state, world, pos, paint);
        } else if (state.contains(STYLE)) {
            var bounds = state.getOutlineShape(world, pos).getBoundingBox();
            if (block instanceof TrapdoorBlock) {
                boolean open = state.get(Properties.OPEN);
                var side = open ? state.get(TrapdoorBlock.FACING).getOpposite()
                        : bounds.minY > 0.5 ? Direction.UP : Direction.DOWN;
                var free = !open ? state.get(TrapdoorBlock.FACING)
                        : state.get(TrapdoorBlock.HALF) == BlockHalf.TOP ? Direction.DOWN : Direction.UP;
                cover(new Sheet(paint, side, 0, 3), state.get(STYLE), 0, free, false);
                return;
            }
            boolean alongX = thinAxis(state, world, pos) == Direction.Axis.Z;
            var side = alongX ? Direction.NORTH : Direction.WEST;
            double near = (alongX ? bounds.minZ : bounds.minX) * 16;
            double thickness = (alongX ? bounds.getLengthZ() : bounds.getLengthX()) * 16;
            door(new Sheet(paint, side, near, thickness), state.get(STYLE),
                    state.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER, handleSide(state));
        } else {
            state.getOutlineShape(world, pos).forEachBox(paint.solid);
        }
    }

    /** The axis a door or trapdoor is thin along. */
    static Direction.Axis thinAxis(BlockState state, BlockView world, BlockPos pos) {
        var bounds = state.getOutlineShape(world, pos).getBoundingBox();
        if (bounds.getLengthY() < Math.min(bounds.getLengthX(), bounds.getLengthZ())) return Direction.Axis.Y;
        return bounds.getLengthX() > bounds.getLengthZ() ? Direction.Axis.Z : Direction.Axis.X;
    }

    private static Direction handleSide(BlockState state) {
        var facing = state.get(Properties.HORIZONTAL_FACING);
        // Wathe doors slide clockwise, so the handle is on the edge that opens first.
        if (state.getBlock() instanceof FrameBlocks.TrainDoor) return facing.rotateYCounterclockwise();
        if (state.get(DoorBlock.OPEN)) return facing;
        return state.get(DoorBlock.HINGE) == DoorHinge.LEFT ? facing.rotateYClockwise() : facing.rotateYCounterclockwise();
    }

    /** A flat piece of the block. Boxes are in pixels, with depth measured from the given side. */
    private record Sheet(Paint paint, Direction side, double near, double thickness) {
        /** @param margin how many pixels to leave out along each edge */
        void draw(ShapePicture picture, int margin) {
            for (var piece : picture.pieces()) draw(piece.groove() ? paint.grooves : paint.solid, piece.area(), piece.inset(), margin);
            // Glass sits in the middle of the sheet, and bars go straight through it.
            if (picture.opening() != null) draw(paint.glass, picture.opening(), 0.45, margin);
        }

        private void draw(BoxConsumer out, ShapePicture.Area area, double inset, int margin) {
            int left = Math.max(area.left(), margin), right = Math.min(area.right(), ShapePicture.SIZE - margin);
            int bottom = Math.max(area.bottom(), margin), top = Math.min(area.top(), ShapePicture.SIZE - margin);
            if (left < right && bottom < top) draw(out, left, bottom, right, top, near + inset * thickness, near + (1 - inset) * thickness);
        }

        void raw(double left, double bottom, double right, double top, double near, double far) {
            draw(paint.solid, left, bottom, right, top, near, far);
        }

        private void draw(BoxConsumer out, double left, double bottom, double right, double top, double near, double far) {
            double l = left / 16, b = bottom / 16, r = right / 16, t = top / 16, n = near / 16, f = far / 16;
            switch (side) {
                case NORTH -> out.consume(l, b, n, r, t, f);
                case SOUTH -> out.consume(l, b, 1 - f, r, t, 1 - n);
                case WEST -> out.consume(n, b, l, f, t, r);
                case EAST -> out.consume(1 - f, b, l, 1 - n, t, r);
                case DOWN -> out.consume(l, n, b, r, f, t);
                case UP -> out.consume(l, 1 - f, b, r, 1 - n, t);
            }
        }

        /** A box centred on the edge towards {@code edge}, from {@code start} pixels inside it. */
        void onEdge(Direction edge, double start, double length, double width, double near, double far) {
            boolean high = edge.getDirection() == Direction.AxisDirection.POSITIVE;
            double from = high ? 16 - start - length : start, to = from + length;
            double low = 8 - width / 2, top = 8 + width / 2;
            boolean across = edge.getAxis() == (side.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            if (across) raw(from, low, to, top, near, far);
            else raw(low, from, top, to, near, far);
        }
    }

    private static void door(Sheet door, FrameStyle style, boolean upper, Direction handle) {
        door.draw(picture("door", style, upper ? 1 : 0), 0);
        if (upper || style == FLAT) return;
        double left = handle.getDirection() == Direction.AxisDirection.POSITIVE ? 13.75 : 0.75;
        door.raw(left, 13, left + 1.5, 15.5, door.near - 0.75, door.near + door.thickness + 0.75);
    }

    /** The fixed outer frame of an entrance, left out where a side panel already closes the edge. */
    private static void rim(BlockState state, BlockView world, BlockPos pos, Paint paint) {
        var rim = new Sheet(paint, state.get(FrameEntrance.ENTRANCE), 0, state.get(STYLE) == FLAT ? 1 : 2);
        var panels = FrameEntrance.sidePanels(world, pos);
        for (Direction edge : Direction.values()) {
            if (edge.getAxis() == rim.side.getAxis()) continue;
            boolean high = edge.getDirection() == Direction.AxisDirection.POSITIVE;
            var axis = edge.getAxis();
            boolean closed = !panels.isEmpty() && panels.getBoundingBoxes().stream().anyMatch(box ->
                    high ? box.getMin(axis) > 0.9 : box.getMax(axis) < 0.1);
            if (closed) continue;
            boolean vertical = axis == Direction.Axis.Y || rim.side.getAxis().isVertical() && axis == Direction.Axis.Z;
            rim.onEdge(edge, 0, 1, vertical ? 16 : 14, 0, rim.thickness);
        }
    }

    /** The moving part of an entrance or hatch, in its closed position. */
    static void cover(BlockState state, Paint paint) {
        var entrance = (FrameEntrance) state.getBlock();
        var style = state.get(STYLE);
        var side = state.get(FrameEntrance.ENTRANCE);
        var free = FrameEntrance.hinge(state).getOpposite();
        var sheet = entrance.hatch ? new Sheet(paint, side, 0, 3)
                : style == FLAT ? new Sheet(paint, side, 0, 1) : new Sheet(paint, side, 0.25, 1.5);
        cover(sheet, style, entrance.hatch ? 0 : 1, free, entrance.isLocked());
    }

    private static void cover(Sheet sheet, FrameStyle style, int margin, Direction free, boolean locked) {
        sheet.draw(picture("cover", style, 0), margin);
        if (style == FLAT) return;
        double face = sheet.near + sheet.thickness;
        sheet.onEdge(free, margin + 0.25, 1, locked ? 4 : 3, face, face + 0.5);
        if (locked) sheet.onEdge(free, margin + 1.25, 1.5, 2, face - 0.5, face + 0.5);
    }
}
