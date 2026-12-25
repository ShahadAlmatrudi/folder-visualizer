package com.code.foldervisualizer;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Composite of the Composite pattern: a folder is as big as everything inside it. */
public class FolderItem extends FSItem {
    private final List<FSItem> children = new ArrayList<>();
    private long files;

    public FolderItem(Path path) {
        super(path);
    }

    public void addChild(FSItem child) {
        child.setParent(this);
        children.add(child);
    }

    public List<FSItem> getChildren() { return Collections.unmodifiableList(children); }

    /** Adds up the children, then keeps them ordered from largest to smallest. */
    @Override
    public long calculateSize() {
        size = 0;
        files = 0;
        for (FSItem child : children) {
            size += child.calculateSize();
            files += child.countFiles();
        }
        children.sort(Comparator.comparingLong(FSItem::getSize).reversed()
                .thenComparing(FSItem::getName, String.CASE_INSENSITIVE_ORDER));
        return size;
    }

    @Override
    public long countFiles() { return files; }

    /** Visits every file below this folder. */
    public void forEachFile(Consumer<FileItem> action) {
        for (FSItem child : children) {
            if (child instanceof FileItem file) action.accept(file);
            else if (child instanceof FolderItem folder) folder.forEachFile(action);
        }
    }

    /** The largest files anywhere below this folder. */
    public List<FileItem> largestFiles(int limit) {
        List<FileItem> all = new ArrayList<>();
        forEachFile(all::add);
        all.sort(Comparator.comparingLong(FSItem::getSize).reversed());
        return List.copyOf(all.subList(0, Math.min(limit, all.size())));
    }
}
