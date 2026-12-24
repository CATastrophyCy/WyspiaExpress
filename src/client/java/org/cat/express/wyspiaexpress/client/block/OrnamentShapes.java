package org.cat.express.wyspiaexpress.client.block;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import org.cat.express.wyspiaexpress.block.OrnamentDesign;
import org.joml.Vector3f;

import java.util.concurrent.ConcurrentHashMap;

/** The shapes of ornaments, taken from the opaque pixels of their textures. */
final class OrnamentShapes {
    private OrnamentShapes() {}

    private static final ConcurrentHashMap<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();

    static void clear() { shapes.clear(); }

    /** The shape of an ornament that is part of the block behind it. */
    static VoxelShape mounted(BlockState state) {
        Direction face = state.get(Properties.FACING);
        return of(state).offset(face.getOffsetX() / 16d, face.getOffsetY() / 16d, face.getOffsetZ() / 16d);
    }

    static VoxelShape of(BlockState state) {
        return shapes.computeIfAbsent(state, key -> {
            var source = OrnamentDesign.block(key).getStateWithProperties(key);
            var model = MinecraftClient.getInstance().getBlockRenderManager().getModel(source);
            for (var quad : model.getQuads(source, null, Random.create(0))) {
                if (quad.getFace() == key.get(Properties.FACING)) return mask(quad);
            }
            return VoxelShapes.empty();
        });
    }

    private static VoxelShape mask(BakedQuad quad) {
        Sprite mask = quad.getSprite();
        var image = mask.getContents();
        int[] vertices = quad.getVertexData();
        int stride = vertices.length / 4;
        Vector3f[] corners = new Vector3f[4];
        for (int i = 0; i < vertices.length; i += stride) {
            boolean right = Float.intBitsToFloat(vertices[i + 4]) > (mask.getMinU() + mask.getMaxU()) / 2;
            boolean bottom = Float.intBitsToFloat(vertices[i + 5]) > (mask.getMinV() + mask.getMaxV()) / 2;
            int corner = (right ? 2 : 0) + (bottom ? 1 : 0);
            corners[corner] = new Vector3f(Float.intBitsToFloat(vertices[i]), Float.intBitsToFloat(vertices[i+1]), Float.intBitsToFloat(vertices[i+2]));
        }
        if (corners[0] == null || corners[1] == null || corners[2] == null) return VoxelShapes.empty();
        Vector3f origin = corners[0];
        Vector3f across = corners[2].sub(origin);
        Vector3f down = corners[1].sub(origin);
        VoxelShape shape = VoxelShapes.empty();
        var normal = quad.getFace().getUnitVector().mul(1 / 64f);
        // Draw the opaque runs of Wathe’s ornament with the chosen material.
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth();) {
                if (image.isPixelTransparent(0, x, y)) { x++; continue; }
                int start = x++;
                while (x < image.getWidth() && !image.isPixelTransparent(0, x, y)) x++;
                var a = new Vector3f(origin).fma((float) start / image.getWidth(), across).fma((float) y / image.getHeight(), down);
                var b = new Vector3f(origin).fma((float) x / image.getWidth(), across).fma((float) (y + 1) / image.getHeight(), down).add(normal);
                shape = VoxelShapes.union(shape, VoxelShapes.cuboid(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
                        Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z)));
            }
        }
        return shape;
    }
}
