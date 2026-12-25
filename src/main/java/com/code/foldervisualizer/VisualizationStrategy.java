package com.code.foldervisualizer;

import javafx.scene.layout.Region;

import java.util.function.Consumer;

/**
 * Strategy pattern: one way of drawing a folder.
 * To add a new view, implement this interface and add it to the list in FolderVisualizerApp.
 */
public interface VisualizationStrategy {

    /** Name shown on the button that selects this view. */
    String name();

    /**
     * Draws a folder.
     *
     * @param folder   the folder to draw, already measured
     * @param width    width available on screen
     * @param height   height available on screen
     * @param onSelect called with the item the user clicks
     */
    Region render(FolderItem folder, double width, double height, Consumer<FSItem> onSelect);
}
