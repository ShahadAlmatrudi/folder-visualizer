package com.code.foldervisualizer;

import java.nio.file.Path;

/** Leaf of the Composite pattern. */
public class FileItem extends FSItem {
    private final FileKind kind;

    public FileItem(Path path, long bytes) {
        super(path);
        this.size = bytes;
        this.kind = FileKind.of(getName());
    }

    public FileKind getKind() { return kind; }

    @Override
    public long calculateSize() { return size; }

    @Override
    public long countFiles() { return 1; }
}
