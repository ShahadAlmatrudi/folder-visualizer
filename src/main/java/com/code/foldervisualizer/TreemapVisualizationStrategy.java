package com.code.foldervisualizer;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.List;
import java.util.function.Consumer;

/** Tiles whose area shows how much space each item takes. Best for spotting what is big. */
public class TreemapVisualizationStrategy implements VisualizationStrategy {
    private static final double GAP = 3;
    private static final double SMALLEST_TILE = 4;
    private static final double FOLDER_PADDING = 5;
    private static final double FOLDER_HEADER = 32;
    private static final int MAX_DEPTH = 3;

    @Override
    public String name() { return "Treemap"; }

    @Override
    public Region render(FolderItem folder, double width, double height, Consumer<FSItem> onSelect) {
        Pane pane = new Pane();
        pane.setMinSize(0, 0);
        pane.setPrefSize(width, height);
        addTiles(pane, folder, 0, 0, width, height, 1, onSelect);
        return pane;
    }

    private void addTiles(Pane pane, FolderItem folder, double x, double y, double width, double height,
                          int depth, Consumer<FSItem> onSelect) {
        List<FSItem> items = folder.getChildren();
        List<Long> sizes = items.stream().map(FSItem::getSize).toList();
        for (TreemapLayout.Tile area : TreemapLayout.layout(sizes, x, y, width, height)) {
            // Tiles too small to see would only slow the window down
            if (area.width() < SMALLEST_TILE || area.height() < SMALLEST_TILE) continue;
            pane.getChildren().add(createTile(items.get(area.index()), area, folder.getSize(), depth, onSelect));
        }
    }

    private Region createTile(FSItem item, TreemapLayout.Tile area, long total, int depth, Consumer<FSItem> onSelect) {
        double width = area.width() - GAP;
        double height = area.height() - GAP;
        boolean showContents = item instanceof FolderItem && depth < MAX_DEPTH && width > 110 && height > 90;

        Region tile = showContents
                ? createOpenFolder((FolderItem) item, width, height, depth, onSelect)
                : createSolidTile(item, width, height);
        tile.setMinSize(width, height);
        tile.setPrefSize(width, height);
        tile.setMaxSize(width, height);
        tile.relocate(area.x(), area.y());
        if (item instanceof FolderItem) tile.getStyleClass().add("folder-tile");

        Tooltip tooltip = new Tooltip(describe(item, total));
        tooltip.setShowDelay(Duration.millis(250));
        Tooltip.install(tile, tooltip);
        tile.setOnMouseClicked(event -> {
            onSelect.accept(item);
            event.consume(); // otherwise the folder around this tile would open too
        });
        return tile;
    }

    /** A folder drawn as a frame with its own contents inside. */
    private Region createOpenFolder(FolderItem folder, double width, double height, int depth, Consumer<FSItem> onSelect) {
        Label name = new Label(folder.getName());
        name.getStyleClass().add("folder-name");
        Label size = new Label(folder.getFormattedSize());
        size.getStyleClass().add("muted");
        size.setMinWidth(Region.USE_PREF_SIZE);
        HBox header = new HBox(8, name);
        if (width > 170) header.getChildren().add(size);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPrefSize(width - 2 * FOLDER_PADDING - 6, FOLDER_HEADER);
        header.setMaxWidth(width - 2 * FOLDER_PADDING - 6);
        header.relocate(FOLDER_PADDING + 4, 0);

        Pane frame = new Pane(header);
        frame.getStyleClass().add("open-folder");
        addTiles(frame, folder, FOLDER_PADDING, FOLDER_HEADER, width - 2 * FOLDER_PADDING + GAP,
                height - FOLDER_HEADER - FOLDER_PADDING + GAP, depth + 1, onSelect);
        return frame;
    }

    private Region createSolidTile(FSItem item, double width, double height) {
        VBox tile = new VBox(2);
        tile.getStyleClass().add("tile");
        tile.setStyle("-fx-background-color: " + FileKind.dominant(item).color() + ";");
        // Only label tiles that have room for readable text
        if (width > 78 && height > 34) {
            Label name = new Label(item.getName());
            name.getStyleClass().add("tile-name");
            tile.getChildren().add(name);
            if (height > 56) {
                Label size = new Label(item.getFormattedSize());
                size.getStyleClass().add("tile-size");
                tile.getChildren().add(size);
            }
        }
        return tile;
    }

    static String describe(FSItem item, long total) {
        String text = String.format("%s%n%s, %.1f%% of this folder",
                item.getName(), item.getFormattedSize(), item.shareOf(total) * 100);
        if (item instanceof FolderItem) text += String.format("%n%,d files. Click to open.", item.countFiles());
        return text;
    }
}
