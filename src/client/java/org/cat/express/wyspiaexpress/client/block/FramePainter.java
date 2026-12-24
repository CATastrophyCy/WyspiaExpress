package org.cat.express.wyspiaexpress.client.block;

import dev.doctor4t.wathe.block.GlassPanelBlock;
import dev.doctor4t.wathe.index.WatheBlocks;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.MaterialFinder;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.block.BlockState;
import net.minecraft.block.TransparentBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockRenderView;
import org.cat.express.wyspiaexpress.block.FrameParts;
import org.cat.express.wyspiaexpress.block.FrameStyle;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.function.Supplier;

/**
 * Draws boxes with the texture of a block, or as an empty frame.
 *
 * @param wallAxis faces along this axis get the light of a full block, see {@link WallLight}
 */
record FramePainter(BlockRenderView world, BlockPos pos, Supplier<Random> random, QuadEmitter emitter, float shade, @Nullable Direction.Axis wallAxis) {
    private static final float GROOVE_SHADE = 0.8f;

    FramePainter(BlockRenderView world, BlockPos pos, Supplier<Random> random, RenderContext context, @Nullable Direction.Axis wallAxis) {
        this(world, pos, random, context.getEmitter(), 1, wallAxis);
    }

    FrameShapes.Paint shape(FrameParts frame, BlockState state, Sprite blank) {
        return new FrameShapes.Paint(with(frame.material(), blank), shaded().with(frame.material(), blank), glass(frame, state));
    }

    private VoxelShapes.BoxConsumer glass(FrameParts frame, BlockState state) {
        var glass = frame.glass();
        // The fixed rim of an entrance has no wall axis and no glass.
        if (wallAxis == null || glass.isAir() && !state.get(FrameStyle.STYLE).hasOwnGlass()) return (x, y, z, X, Y, Z) -> { };
        // Wathe’s golden panel has nearly invisible glass with two streaks of light, so it fits every door.
        if (glass.isAir()) glass = WatheBlocks.GOLDEN_GLASS_PANEL.getDefaultState();
        var faces = new ArrayList<Face>();
        for (var direction : Direction.AxisDirection.values()) {
            var side = Direction.from(wallAxis, direction);
            var face = face(side, glass, null);
            if (!(glass.getBlock() instanceof TransparentBlock)) face = new Face(emitter, side, paneSprite(glass), -1, Fill.CORNERS, false, face.light);
            faces.add(face.translucent(isTranslucent(glass)));
        }
        return (x, y, z, X, Y, Z) -> {
            for (var face : faces) face.box(x, y, z, X, Y, Z);
        };
    }

    private static Sprite paneSprite(BlockState glass) {
        var model = MinecraftClient.getInstance().getBlockRenderManager().getModel(glass);
        if (glass.getBlock() instanceof GlassPanelBlock) {
            // Its particle is the metal edge.
            for (var quad : model.getQuads(glass, null, Random.create(0))) {
                if (quad.getSprite() != model.getParticleSprite()) return quad.getSprite();
            }
        }
        return model.getParticleSprite();
    }

    private FramePainter shaded() { return new FramePainter(world, pos, random, emitter, GROOVE_SHADE, wallAxis); }

    VoxelShapes.BoxConsumer with(BlockState material, Sprite blank, Direction... only) {
        var faces = new ArrayList<Face>();
        for (Direction face : only.length == 0 ? Direction.values() : only) faces.add(face(face, material, blank));
        return (x, y, z, X, Y, Z) -> {
            for (var face : faces) face.box(x, y, z, X, Y, Z);
        };
    }

    private Face face(Direction face, BlockState material, Sprite blank) {
        var light = face.getAxis() == wallAxis ? WallLight.of(world, pos, face) : null;
        if (material.isAir()) return new Face(emitter, face, blank, shade(-1), Fill.FRAME, false, light);
        var client = MinecraftClient.getInstance();
        var model = client.getBlockRenderManager().getModel(material);
        var quads = model.getQuads(material, face, random.get());
        if (quads.isEmpty()) return new Face(emitter, face, model.getParticleSprite(), shade(-1), Fill.TEXTURE, false, light);
        var quad = quads.getFirst();
        int color = quad.hasColor() ? client.getBlockColors().getColor(material, world, pos, quad.getColorIndex()) | 0xff000000 : -1;
        return new Face(emitter, face, quad.getSprite(), shade(color), Fill.TEXTURE, false, light);
    }

    private int shade(int color) {
        return ColorHelper.Argb.mixColor(color, ColorHelper.Argb.fromFloats(1, shade, shade, shade));
    }

    static boolean isTranslucent(BlockState glass) {
        return !glass.isAir() && RenderLayers.getBlockLayer(glass) == RenderLayer.getTranslucent();
    }

    /** FRAME shows both sides of a see-through texture. CORNERS keeps the corners of a texture in the corners of the face. */
    enum Fill { TEXTURE, FRAME, CORNERS }

    static MaterialFinder material(QuadEmitter emitter) {
        return RendererAccess.INSTANCE.getRenderer().materialFinder().copyFrom(emitter.material());
    }

    record Face(QuadEmitter emitter, Direction face, Sprite sprite, int color, Fill fill, boolean isTranslucent, @Nullable WallLight light) {
        Face translucent(boolean translucent) { return new Face(emitter, face, sprite, color, fill, translucent, light); }

        void box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
            float x = (float) minX, y = (float) minY, z = (float) minZ;
            float X = (float) maxX, Y = (float) maxY, Z = (float) maxZ;
            switch (face) {
                case NORTH -> square(1-X, y, 1-x, Y, z);
                case SOUTH -> square(x, y, X, Y, 1-Z);
                case EAST -> square(1-Z, y, 1-z, Y, 1-X);
                case WEST -> square(z, y, Z, Y, x);
                case UP -> square(x, 1-Z, X, 1-z, 1-Y);
                case DOWN -> square(x, z, X, Z, y);
            }
        }

        private void square(float left, float bottom, float right, float top, float depth) {
            if (fill == Fill.TEXTURE) {
                // Parts that reach out of the block would take their texture from outside the sprite.
                float across = Math.min(left, 0) + Math.max(right - 1, 0), along = Math.min(bottom, 0) + Math.max(top - 1, 0);
                emitter.square(face, left - across, bottom - along, right - across, top - along, depth).spriteBake(sprite, QuadEmitter.BAKE_LOCK_UV);
                if (across != 0 || along != 0) {
                    var uv = new float[8];
                    for (int i = 0; i < 4; i++) {
                        uv[2 * i] = emitter.u(i);
                        uv[2 * i + 1] = emitter.v(i);
                    }
                    emitter.square(face, left, bottom, right, top, depth);
                    for (int i = 0; i < 4; i++) emitter.uv(i, uv[2 * i], uv[2 * i + 1]);
                }
                emitter.color(color, color, color, color);
                emit(face, left, bottom, right, top, depth);
                return;
            }
            quarters(face, left, bottom, right, top, depth);
            if (fill == Fill.CORNERS) return;
            // The middle is open, so the inside of each face shows too. It sits slightly inward to not flicker against a neighbour.
            float inside = 1 - depth - 0.002f;
            if (face.getAxis().isVertical()) quarters(face.getOpposite(), left, 1 - top, right, 1 - bottom, inside);
            else quarters(face.getOpposite(), 1 - right, bottom, 1 - left, top, inside);
        }

        private void quarters(Direction face, float left, float bottom, float right, float top, float depth) {
            // Each quarter takes the matching corner of the texture, so the border keeps its width on any size of face.
            float x = (left + right) / 2, y = (bottom + top) / 2, w = right - x, h = top - y;
            corner(face, left, y, x, top, depth, 0, 0);
            corner(face, x, y, right, top, depth, 1 - w, 0);
            corner(face, left, bottom, x, y, depth, 0, 1 - h);
            corner(face, x, bottom, right, y, depth, 1 - w, 1 - h);
        }

        private void corner(Direction face, float left, float bottom, float right, float top, float depth, float u, float v) {
            float U = u + right - left, V = v + top - bottom;
            emitter.square(face, left, bottom, right, top, depth);
            emitter.uv(0, u, v).uv(1, u, V).uv(2, U, V).uv(3, U, v);
            emitter.spriteBake(sprite, QuadEmitter.BAKE_NORMALIZED).color(color, color, color, color);
            emit(face, left, bottom, right, top, depth);
        }

        private void emit(Direction face, float left, float bottom, float right, float top, float depth) {
            if (isTranslucent) emitter.material(material(emitter).blendMode(BlendMode.TRANSLUCENT).find());
            boolean outside = Math.min(left, bottom) < 0 || Math.max(right, top) > 1;
            // Smooth lighting turns black on faces that reach out of the block, such as those of door handles.
            if (outside) emitter.material(material(emitter).ambientOcclusion(TriState.FALSE).find());
            else if (light != null && depth > 0.001f) light.apply(emitter, face);
            emitter.emit();
        }
    }
}
