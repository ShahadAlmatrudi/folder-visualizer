package com.code.foldervisualizer;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.function.Consumer;

/** The folder structure as an expandable tree. Best for seeing where things are. */
public class TreeVisualizationStrategy implements VisualizationStrategy {

    @Override
    public String name() { return "Tree"; }

    @Override
    public Region render(FolderItem folder, double width, double height, Consumer<FSItem> onSelect) {
        TreeView<FSItem> tree = new TreeView<>(new LazyTreeItem(folder));
        tree.getRoot().setExpanded(true);
        // Items are sorted by size, so this opens the largest one
        if (!tree.getRoot().getChildren().isEmpty()) tree.getRoot().getChildren().get(0).setExpanded(true);
        tree.setCellFactory(view -> new ItemCell(folder.getSize()));
        tree.setOnMouseClicked(event -> {
            TreeItem<FSItem> selected = tree.getSelectionModel().getSelectedItem();
            if (event.getClickCount() == 2 && selected != null && selected.getValue() != folder) {
                onSelect.accept(selected.getValue());
            }
        });
        return tree;
    }

    /** Creates its children only when they are needed, so very large folders still open quickly. */
    private static final class LazyTreeItem extends TreeItem<FSItem> {
        private boolean loaded;

        LazyTreeItem(FSItem item) { super(item); }

        @Override
        public boolean isLeaf() {
            return !(getValue() instanceof FolderItem folder) || folder.getChildren().isEmpty();
        }

        @Override
        public javafx.collections.ObservableList<TreeItem<FSItem>> getChildren() {
            if (!loaded) {
                loaded = true;
                if (getValue() instanceof FolderItem folder) {
                    super.getChildren().setAll(folder.getChildren().stream().map(LazyTreeItem::new).toList());
                }
            }
            return super.getChildren();
        }
    }

    private static final class ItemCell extends TreeCell<FSItem> {
        private final long total;

        ItemCell(long total) { this.total = total; }

        @Override
        protected void updateItem(FSItem item, boolean empty) {
            super.updateItem(item, empty);
            setText(null);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            Region dot = new Region();
            dot.setMinSize(10, 10);
            dot.setMaxSize(10, 10);
            dot.setStyle("-fx-background-radius: 3; -fx-background-color: " + FileKind.dominant(item).color() + ";");
            Label name = new Label(item.getName());
            name.getStyleClass().add(item instanceof FolderItem ? "folder-name" : "file-name");
            Region space = new Region();
            HBox.setHgrow(space, Priority.ALWAYS);
            HBox row = new HBox(8, dot, name, space,
                    BarChartVisualizationStrategy.column(item.getFormattedSize(), BarChartVisualizationStrategy.SIZE_WIDTH),
                    BarChartVisualizationStrategy.column(String.format("%.1f%%", item.shareOf(total) * 100),
                            BarChartVisualizationStrategy.SHARE_WIDTH));
            row.setAlignment(Pos.CENTER_LEFT);
            setGraphic(row);
        }
    }
}
