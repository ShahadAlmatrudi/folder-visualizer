package com.code.foldervisualizer;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits a rectangle into tiles whose areas match the given values.
 * Uses the squarified treemap algorithm (Bruls, Huizing and van Wijk, 2000), which keeps
 * tiles close to square so they are easy to compare. No JavaFX here, so it can be tested alone.
 */
public final class TreemapLayout {

    public record Tile(int index, double x, double y, double width, double height) { }

    private TreemapLayout() { }

    /** Values must be ordered from largest to smallest. Values of zero or less get no tile. */
    public static List<Tile> layout(List<Long> values, double x, double y, double width, double height) {
        List<Tile> tiles = new ArrayList<>();
        int count = 0;
        double total = 0;
        for (long value : values) {
            if (value <= 0) break;
            total += value;
            count++;
        }
        if (total <= 0 || width <= 0 || height <= 0) return tiles;

        double scale = width * height / total;
        int start = 0;
        while (start < count) {
            double side = Math.min(width, height);
            int end = start + 1;
            double sum = values.get(start) * scale;
            double worst = worstRatio(values.get(start) * scale, values.get(start) * scale, sum, side);
            while (end < count) {
                double nextSum = sum + values.get(end) * scale;
                double nextWorst = worstRatio(values.get(start) * scale, values.get(end) * scale, nextSum, side);
                if (nextWorst > worst) break;
                sum = nextSum;
                worst = nextWorst;
                end++;
            }

            double thickness = sum / side;
            double offset = 0;
            for (int i = start; i < end; i++) {
                double length = values.get(i) * scale / thickness;
                tiles.add(width >= height
                        ? new Tile(i, x, y + offset, thickness, length)
                        : new Tile(i, x + offset, y, length, thickness));
                offset += length;
            }
            if (width >= height) {
                x += thickness;
                width = Math.max(0, width - thickness);
            } else {
                y += thickness;
                height = Math.max(0, height - thickness);
            }
            start = end;
        }
        return tiles;
    }

    private static double worstRatio(double largest, double smallest, double sum, double side) {
        double sumSquared = sum * sum;
        double sideSquared = side * side;
        return Math.max(sideSquared * largest / sumSquared, sumSquared / (sideSquared * smallest));
    }
}
