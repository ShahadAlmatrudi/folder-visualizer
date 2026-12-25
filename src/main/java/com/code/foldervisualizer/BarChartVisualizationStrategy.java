package com.code.foldervisualizer;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;

/** One bar per item, from largest to smallest. Best for comparing exact sizes. */
public class BarChartVisualizationStrategy implements VisualizationStrategy {
    private static final int MAX_ROWS = 300;
    private static final double NAME_WIDTH = 220;
    static final double SIZE_WIDTH = 80;
    static final double SHARE_WIDTH = 52;

    @Override
    public String name() { return "Bars"; }

    @Override
    public Region render(FolderItem folder, double width, double height, Consumer<FSItem> onSelect) {
        VBox rows = new VBox(4);
        List<FSItem> items = folder.getChildren();
        long largest = items.isEmpty() ? 0 : items.get(0).getSize();
        double barSpace = Math.max(60, width - NAME_WIDTH - SIZE_WIDTH - SHARE_WIDTH - 70);

        items.stream().limit(MAX_ROWS)
                .forEach(item -> rows.getChildren().add(createRow(item, largest, folder.getSize(), barSpace, onSelect)));
        if (items.size() > MAX_ROWS) {
            Label rest = new Label(String.format("%,d smaller items are not shown", items.size() - MAX_ROWS));
            rest.getStyleClass().add("muted");
            rows.getChildren().add(rest);
        }

        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    /** Right-aligned text with a fixed width, so numbers line up from row to row. */
    static Label column(String text, double width) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setMinWidth(width);
        label.setAlignment(Pos.CENTER_RIGHT);
        return label;
    }

    private HBox createRow(FSItem item, long largest, long total, double barSpace, Consumer<FSItem> onSelect) {
        Label name = new Label(item.getName());
        name.getStyleClass().add(item instanceof FolderItem ? "folder-name" : "file-name");
        name.setMinWidth(NAME_WIDTH);
        name.setPrefWidth(NAME_WIDTH);
        name.setMaxWidth(NAME_WIDTH);

        Region bar = new Region();
        double barWidth = Math.max(3, item.shareOf(largest) * barSpace);
        bar.setMinSize(barWidth, 18);
        bar.setPrefSize(barWidth, 18);
        bar.setMaxSize(barWidth, 18);
        bar.setStyle("-fx-background-radius: 4; -fx-background-color: " + FileKind.dominant(item).color() + ";");
        StackPane track = new StackPane(bar);
        track.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(track, Priority.ALWAYS);

        HBox row = new HBox(12, name, track, column(item.getFormattedSize(), SIZE_WIDTH),
                column(String.format("%.0f%%", item.shareOf(total) * 100), SHARE_WIDTH));
        row.getStyleClass().add("row");
        if (item instanceof FolderItem) row.getStyleClass().add("folder-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setOnMouseClicked(event -> onSelect.accept(item));
        return row;
    }
}
