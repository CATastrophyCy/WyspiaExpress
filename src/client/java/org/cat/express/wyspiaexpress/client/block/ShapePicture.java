package org.cat.express.wyspiaexpress.client.block;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/**
 * A door, half a door or a cover, read from a picture in {@code assets/wyspiaexpress/frame_shapes}. Every character is one pixel:
 * <pre>
 * #  the full thickness
 * +  a raised board, slightly thinner
 * =  a bar or plate, thinner
 * -  a groove, thinnest and drawn darker
 * .  an opening, which can hold glass
 * </pre>
 *
 * @param opening the area around all openings, or null if there are none
 */
record ShapePicture(List<Piece> pieces, @Nullable Area opening) {
    static final int SIZE = 16;
    private static final String LAYERS = "#+=-.";
    private static final double[] INSETS = {0, 0.12, 0.2, 0.3};
    private static final int GROOVE = 3, OPENING = 4;

    /** In pixels, from the bottom left. */
    record Area(int left, int bottom, int right, int top) {}

    /** @param inset how much thinner the piece is on both faces, as a part of the whole thickness */
    record Piece(Area area, double inset, boolean groove) {}

    /** Reads a picture of a number of blocks on top of each other, and returns the lowest block first. */
    static List<ShapePicture> read(String name, List<String> rows, int blocks) {
        if (rows.size() != SIZE * blocks || rows.stream().anyMatch(row -> row.length() != SIZE)) {
            throw new IllegalArgumentException("Frame shape " + name + " must have " + SIZE * blocks + " rows of " + SIZE + " characters");
        }
        var pictures = new ArrayList<ShapePicture>();
        for (int block = 0; block < blocks; block++) {
            var layers = new int[SIZE][];
            for (int y = 0; y < SIZE; y++) {
                layers[y] = rows.get(rows.size() - 1 - block * SIZE - y).chars().map(LAYERS::indexOf).toArray();
                for (int layer : layers[y]) if (layer < 0) throw new IllegalArgumentException("Frame shape " + name + " can only use " + LAYERS);
            }
            pictures.add(read(layers));
        }
        return pictures;
    }

    /**
     * Turns the pixels into as few boxes as possible. A piece goes on behind thicker ones, so a board with rivets is one box
     * with the rivets on top of it, and an empty frame keeps one open middle.
     */
    private static ShapePicture read(int[][] layers) {
        var pieces = new ArrayList<Piece>();
        var done = new boolean[SIZE][SIZE];
        Area opening = null;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (done[y][x]) continue;
                int layer = layers[y][x];
                int row = y;
                int right = grow(x, i -> fits(layers, done, row, i, layer), i -> layers[row][i] == layer);
                int left = x;
                int top = grow(y, i -> IntStream.range(left, right).allMatch(k -> fits(layers, done, i, k, layer)),
                        i -> IntStream.range(left, right).anyMatch(k -> layers[i][k] == layer));
                for (int i = y; i < top; i++) for (int k = x; k < right; k++) if (layers[i][k] == layer) done[i][k] = true;
                var area = new Area(x, y, right, top);
                if (layer != OPENING) pieces.add(new Piece(area, INSETS[layer], layer == GROOVE));
                else opening = opening == null ? area : new Area(Math.min(opening.left, x), Math.min(opening.bottom, y),
                        Math.max(opening.right, right), Math.max(opening.top, top));
            }
        }
        return new ShapePicture(List.copyOf(pieces), opening);
    }

    private static boolean fits(int[][] layers, boolean[][] done, int y, int x, int layer) {
        return layers[y][x] == layer ? !done[y][x] : layer != OPENING && layers[y][x] < layer;
    }

    /** Goes on for as long as the pixels fit, and then ends after the last one of the same layer. */
    private static int grow(int start, IntPredicate fits, IntPredicate isSame) {
        int end = start + 1;
        for (int i = end; i < SIZE && fits.test(i); i++) if (isSame.test(i)) end = i + 1;
        return end;
    }
}
