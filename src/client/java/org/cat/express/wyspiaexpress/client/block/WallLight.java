package org.cat.express.wyspiaexpress.client.block;

import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockRenderView;
import org.jetbrains.annotations.Nullable;

/**
 * The smooth light that a full block has on one side. Doors use it at any depth, because the blocks around them
 * would otherwise shade them darker than a wall with the same texture, and light from behind would shine through.
 *
 * @param corners shadow, block light and sky light for each corner of the side, with one bit per axis
 */
record WallLight(Direction side, Direction.Axis a, Direction.Axis b, float[][] corners) {
    static @Nullable WallLight of(BlockRenderView world, BlockPos pos, Direction side) {
        if (!MinecraftClient.isAmbientOcclusionEnabled()) return null;
        var a = side.getAxis() == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X;
        var b = side.getAxis() == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z;
        var front = pos.offset(side);
        var middle = sample(world, front, null);
        var corners = new float[4][3];
        for (int i = 0; i < 4; i++) {
            var alongA = Direction.from(a, (i & 1) == 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
            var alongB = Direction.from(b, (i & 2) == 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
            var first = sample(world, front.offset(alongA), middle);
            var second = sample(world, front.offset(alongB), middle);
            // Two solid neighbours hide the block diagonally between them.
            var last = first[0] < 1 && second[0] < 1 ? first : sample(world, front.offset(alongA).offset(alongB), middle);
            for (int k = 0; k < 3; k++) corners[i][k] = (middle[k] + first[k] + second[k] + last[k]) / 4;
        }
        return new WallLight(side, a, b, corners);
    }

    private static float[] sample(BlockRenderView world, BlockPos pos, float[] fallback) {
        var state = world.getBlockState(pos);
        int light = WorldRenderer.getLightmapCoordinates(world, state, pos);
        float shadow = state.getAmbientOcclusionLightLevel(world, pos);
        // Solid blocks are dark inside, which says nothing about the light in front of the wall.
        if (light == 0 && fallback != null) return new float[]{shadow, fallback[1], fallback[2]};
        return new float[]{shadow, light & 0xffff, light >>> 16};
    }

    void apply(QuadEmitter emitter, Direction face) {
        // The back of an empty frame faces the other way and keeps its normal light.
        if (face != side) return;
        for (int i = 0; i < 4; i++) {
            float u = MathHelper.clamp(emitter.posByIndex(i, a.ordinal()), 0, 1), v = MathHelper.clamp(emitter.posByIndex(i, b.ordinal()), 0, 1);
            var light = new float[3];
            for (int k = 0; k < 3; k++) {
                light[k] = MathHelper.lerp(v, MathHelper.lerp(u, corners[0][k], corners[1][k]), MathHelper.lerp(u, corners[2][k], corners[3][k]));
            }
            emitter.color(i, ColorHelper.Argb.mixColor(emitter.color(i), ColorHelper.Argb.fromFloats(1, light[0], light[0], light[0])));
            emitter.lightmap(i, (int) light[1] | (int) light[2] << 16);
        }
        // The cull face makes the renderer add the light in front of the wall instead of the light inside the doorway.
        emitter.material(FramePainter.material(emitter).ambientOcclusion(TriState.FALSE).find()).cullFace(side);
    }
}
