package org.cat.express.wyspiaexpress.client.ui;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.ChunkStatus;
import org.cat.express.wyspiaexpress.WyspiaExpressBlocks;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent;
import org.cat.express.wyspiaexpress.components.PlayerConfigComponent.Option;

import java.util.ArrayList;
import java.util.List;

public final class VentHighlights {
    private static final int RANGE = 32;
    private static final List<BlockPos> vents = new ArrayList<>();

    private VentHighlights() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!isEnabled(client) || client.world == null || client.getCameraEntity() == null) {
                vents.clear();
            } else if (client.world.getTime() % 10 == 0) {
                findVents(client.world, client.getCameraEntity().getBlockPos());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> vents.clear());
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(VentHighlights::render);
    }

    private static boolean isEnabled(MinecraftClient client) {
        var player = client.player;
        return player != null && PlayerConfigComponent.canEdit(player, Option.HIGHLIGHT_VENTS)
                && PlayerConfigComponent.KEY.get(player).isEnabled(Option.HIGHLIGHT_VENTS);
    }

    private static void findVents(ClientWorld world, BlockPos center) {
        vents.clear();
        int bottom = Math.max(world.getBottomSectionCoord(), (center.getY() - RANGE) >> 4);
        int top = Math.min(world.getTopSectionCoord() - 1, (center.getY() + RANGE) >> 4);
        for (int x = (center.getX() - RANGE) >> 4; x <= (center.getX() + RANGE) >> 4; x++) {
            for (int z = (center.getZ() - RANGE) >> 4; z <= (center.getZ() + RANGE) >> 4; z++) {
                var chunk = world.getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockPos pos : chunk.getBlockEntityPositions()) {
                    if (!ventLadders(world, pos).isEmpty() && !WyspiaExpressBlocks.isVent(world.getBlockState(pos))
                            && pos.isWithinDistance(center, RANGE)) vents.add(pos.toImmutable());
                }
                for (int y = bottom; y <= top; y++) {
                    var section = chunk.getSection(world.sectionCoordToIndex(y));
                    if (!section.hasAny(WyspiaExpressBlocks::isVent)) continue;
                    int minX = x << 4;
                    int minY = y << 4;
                    int minZ = z << 4;
                    for (BlockPos pos : BlockPos.iterate(minX, minY, minZ, minX + 15, minY + 15, minZ + 15)) {
                        if (WyspiaExpressBlocks.isVent(section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15))
                                && pos.isWithinDistance(center, RANGE)) {
                            vents.add(pos.toImmutable());
                        }
                    }
                }
            }
        }
    }

    private static void render(WorldRenderContext context) {
        if (vents.isEmpty() || !isEnabled(MinecraftClient.getInstance())
                || context.matrixStack() == null || context.consumers() == null) return;
        var cameraOffset = context.camera().getPos().negate();
        var lines = context.consumers().getBuffer(RenderLayer.getLines());
        ClientWorld world = context.world();
        for (BlockPos pos : vents) {
            var state = world.getBlockState(pos);
            var shapes = new ArrayList<>(ventLadders(world, pos));
            if (WyspiaExpressBlocks.isVent(state)) shapes.add(state.getOutlineShape(world, pos));
            for (var shape : shapes) for (var box : shape.getBoundingBoxes()) {
                WorldRenderer.drawBox(context.matrixStack(), lines, box.expand(0.002).offset(pos).offset(cameraOffset),
                        1.0F, 0.72F, 0.2F, 1.0F);
            }
        }
    }

    private static List<VoxelShape> ventLadders(ClientWorld world, BlockPos pos) {
        return world.getBlockEntityRenderData(pos) instanceof FrameParts frame ? frame.ventLadders(world, pos) : List.of();
    }
}
