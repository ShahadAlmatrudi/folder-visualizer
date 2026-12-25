package com.code.foldervisualizer;

import java.nio.file.Path;

/** Component of the Composite pattern: a file or a folder that has a name, a path and a size. */
public abstract class FSItem {
    private final Path path;
    private final String name;
    protected long size;
    private FolderItem parent;

    protected FSItem(Path path) {
        this.path = path;
        Path last = path.getFileName();
        this.name = last == null ? path.toString() : last.toString();
    }

    public Path getPath() { return path; }

    public String getName() { return name; }

    public long getSize() { return size; }

    public FolderItem getParent() { return parent; }

    void setParent(FolderItem parent) { this.parent = parent; }

    /** Computes and stores the size of this item, including everything inside it. */
    public abstract long calculateSize();

    /** Number of files this item represents. */
    public abstract long countFiles();

    /** This item's share of a total, between 0 and 1. */
    public double shareOf(long total) {
        return total <= 0 ? 0 : (double) size / total;
    }

    public String getFormattedSize() { return formatSize(size); }

    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        String[] units = {"KB", "MB", "GB", "TB"};
        double value = bytes;
        int unit = -1;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format("%.1f %s", value, units[unit]);
    }
}
