package org.cat.express.wyspiaexpress.client.ui;

import dev.doctor4t.wathe.Wathe;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MarkerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent.Option;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Marks the floor tiles where a standing player passes Wathe's Fresh air check. */
public final class FreshAirHighlights {
    private static final int RANGE = 16;
    private static final int VERTICAL_RANGE = 8;
    private static final int FILL = 0x385DF3D1;
    private static final int OUTLINE = 0xFF5DF3D1;
    private static final double[] STANDING_SPOTS = {0.5, 0.01, 0.99, 0.25, 0.75};
    /** The block a player's feet are in, with the surfaces they can stand on there. */
    private static final Map<BlockPos, List<Box>> tiles = new HashMap<>();
    private static BlockPos center = BlockPos.ORIGIN;

    private FreshAirHighlights() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!isEnabled(client) || client.world == null || client.getCameraEntity() == null) {
                tiles.clear();
            } else if (client.world.getTime() % 10 == 0) {
                findTiles(client.world, client.getCameraEntity().getBlockPos());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> tiles.clear());
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(FreshAirHighlights::render);
    }

    private static boolean isEnabled(MinecraftClient client) {
        var player = client.player;
        return player != null && PlayerConfigComponent.canEdit(player, Option.HIGHLIGHT_FRESH_AIR)
                && PlayerConfigComponent.KEY.get(player).isEnabled(Option.HIGHLIGHT_FRESH_AIR);
    }

    private static void findTiles(ClientWorld world, BlockPos newCenter) {
        tiles.clear();
        center = newCenter;
        // Never spawned. It only carries an eye position into Wathe's own check.
        var eyes = new MarkerEntity(EntityType.MARKER, world);
        for (BlockPos pos : BlockPos.iterateOutwards(center, RANGE, VERTICAL_RANGE, RANGE)) {
            var surfaces = new ArrayList<Box>();
            for (Box box : floorBoxes(world, pos)) {
                Vec3d feet = new Vec3d(pos.getX() + 0.5, box.maxY, pos.getZ() + 0.5);
                if (hasFreshAir(eyes, feet) && canStandOn(world, pos, box)) surfaces.add(box);
            }
            if (!surfaces.isEmpty()) tiles.put(pos.toImmutable(), surfaces);
        }
    }

    /** Everything a player with their feet in this block could stand on, including fences reaching up from below. */
    private static List<Box> floorBoxes(ClientWorld world, BlockPos pos) {
        var inside = world.getBlockState(pos).getCollisionShape(world, pos);
        if (inside == VoxelShapes.fullCube()) return List.of();
        BlockPos below = pos.down();
        var ground = world.getBlockState(below).getCollisionShape(world, below);
        if (inside.isEmpty() && ground.isEmpty()) return List.of();
        var boxes = new ArrayList<Box>();
        for (Box box : inside.getBoundingBoxes()) boxes.add(box.offset(pos));
        for (Box box : ground.getBoundingBoxes()) boxes.add(box.offset(below));
        boxes.removeIf(box -> box.maxY < pos.getY() - 1.0E-5 || box.maxY >= pos.getY() + 1 - 1.0E-5);
        return boxes;
    }

    /** Fences, panels and open trapdoors can block the middle of a tile and still leave room to stand at its edge. */
    private static boolean canStandOn(ClientWorld world, BlockPos pos, Box floor) {
        for (double x : STANDING_SPOTS) {
            for (double z : STANDING_SPOTS) {
                Box body = PlayerEntity.STANDING_DIMENSIONS.getBoxAt(pos.getX() + x, floor.maxY, pos.getZ() + z).contract(1.0E-6);
                boolean supported = body.minX < floor.maxX && body.maxX > floor.minX && body.minZ < floor.maxZ && body.maxZ > floor.minZ;
                if (supported && world.isSpaceEmpty(body)) return true;
            }
        }
        return false;
    }

    private static boolean hasFreshAir(Entity eyes, Vec3d feet) {
        eyes.setPosition(feet.add(0, PlayerEntity.STANDING_DIMENSIONS.eyeHeight() - eyes.getStandingEyeHeight(), 0));
        return Wathe.isSkyVisibleAdjacent(eyes);
    }

    private static void render(WorldRenderContext context) {
        if (tiles.isEmpty() || !isEnabled(MinecraftClient.getInstance())
                || context.matrixStack() == null || context.consumers() == null) return;
        var matrix = context.matrixStack().peek();
        var camera = context.camera().getPos();
        var fill = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        tiles.forEach((pos, surfaces) -> surfaces.forEach(surface -> {
            Box top = surface.offset(camera.negate());
            float y = (float) (visibleTop(pos, surface) + 0.02 - camera.y);
            fill.vertex(matrix, (float) top.minX, y, (float) top.minZ).color(FILL);
            fill.vertex(matrix, (float) top.minX, y, (float) top.maxZ).color(FILL);
            fill.vertex(matrix, (float) top.maxX, y, (float) top.maxZ).color(FILL);
            fill.vertex(matrix, (float) top.maxX, y, (float) top.minZ).color(FILL);
        }));
        var lines = context.consumers().getBuffer(RenderLayer.getLines());
        tiles.forEach((pos, surfaces) -> surfaces.forEach(surface -> {
            double halfX = surface.getLengthX() / 2;
            double halfZ = surface.getLengthZ() / 2;
            Vec3d middle = new Vec3d(surface.minX + halfX, visibleTop(pos, surface) + 0.025, surface.minZ + halfZ).subtract(camera);
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos neighbor = pos.offset(side);
                // The end of the scanned area is not the end of the fresh air.
                if (!isInRange(neighbor) || continues(surface, side, tiles.getOrDefault(neighbor, List.of()))) continue;
                boolean alongZ = side.getAxis() == Direction.Axis.X;
                Vec3d edge = middle.offset(side, alongZ ? halfX : halfZ);
                Direction along = side.rotateYClockwise();
                line(lines, matrix, edge.offset(along, alongZ ? -halfZ : -halfX), edge.offset(along, alongZ ? halfZ : halfX), along);
            }
        }));
    }

    /** Fences hold players half a block above where they appear to end. */
    private static double visibleTop(BlockPos pos, Box surface) {
        return surface.minY < pos.getY() ? pos.getY() : surface.maxY;
    }

    /** Whether the next tile carries on with the same floor, so no border is needed between them. */
    private static boolean continues(Box surface, Direction side, List<Box> neighbors) {
        Box next = surface.offset(side.getOffsetX(), 0, side.getOffsetZ());
        return neighbors.stream().anyMatch(other -> Math.abs(other.maxY - next.maxY) < 1.0E-5
                && Math.abs(other.minX - next.minX) < 1.0E-5 && Math.abs(other.maxX - next.maxX) < 1.0E-5
                && Math.abs(other.minZ - next.minZ) < 1.0E-5 && Math.abs(other.maxZ - next.maxZ) < 1.0E-5);
    }

    private static boolean isInRange(BlockPos pos) {
        return Math.abs(pos.getX() - center.getX()) <= RANGE && Math.abs(pos.getZ() - center.getZ()) <= RANGE;
    }

    private static void line(VertexConsumer lines, MatrixStack.Entry matrix, Vec3d start, Vec3d end, Direction along) {
        for (Vec3d point : new Vec3d[]{start, end}) {
            lines.vertex(matrix, (float) point.x, (float) point.y, (float) point.z).color(OUTLINE)
                    .normal(matrix, along.getOffsetX(), 0, along.getOffsetZ());
        }
    }
}
