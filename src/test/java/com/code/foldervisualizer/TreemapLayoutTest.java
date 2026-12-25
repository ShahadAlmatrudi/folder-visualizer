package com.code.foldervisualizer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreemapLayoutTest {

    @Test
    void tileAreasMatchTheValues() {
        List<Long> values = List.of(600L, 600L, 400L, 300L, 200L, 200L, 100L);
        List<TreemapLayout.Tile> tiles = TreemapLayout.layout(values, 0, 0, 600, 400);
        assertEquals(values.size(), tiles.size());
        for (TreemapLayout.Tile tile : tiles) {
            assertEquals(values.get(tile.index()) * 100.0, tile.width() * tile.height(), 0.01);
        }
    }

    @Test
    void tilesStayInsideAndDoNotOverlap() {
        List<TreemapLayout.Tile> tiles =
                TreemapLayout.layout(List.of(900L, 500L, 220L, 90L, 41L, 12L, 3L, 1L), 10, 20, 500, 300);
        for (int i = 0; i < tiles.size(); i++) {
            TreemapLayout.Tile a = tiles.get(i);
            assertTrue(a.x() >= 9.99 && a.y() >= 19.99);
            assertTrue(a.x() + a.width() <= 510.01 && a.y() + a.height() <= 320.01);
            for (int j = i + 1; j < tiles.size(); j++) {
                TreemapLayout.Tile b = tiles.get(j);
                double overlapX = Math.min(a.x() + a.width(), b.x() + b.width()) - Math.max(a.x(), b.x());
                double overlapY = Math.min(a.y() + a.height(), b.y() + b.height()) - Math.max(a.y(), b.y());
                assertTrue(overlapX < 0.01 || overlapY < 0.01);
            }
        }
    }

    @Test
    void emptyItemsGetNoTile() {
        assertEquals(1, TreemapLayout.layout(List.of(5L, 0L, 0L), 0, 0, 100, 100).size());
        assertTrue(TreemapLayout.layout(List.of(), 0, 0, 100, 100).isEmpty());
        assertTrue(TreemapLayout.layout(List.of(0L), 0, 0, 100, 100).isEmpty());
    }
}
