package com.code.foldervisualizer;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Groups file extensions, so the charts can show what kind of files take up the space. */
public enum FileKind {
    IMAGES("Images", "#9C4F78", Set.of("png", "jpg", "jpeg", "gif", "webp", "svg", "heic", "bmp", "tiff", "psd")),
    VIDEO("Video", "#B5533C", Set.of("mp4", "mov", "mkv", "avi", "webm", "m4v")),
    AUDIO("Audio", "#6F5AA6", Set.of("mp3", "wav", "flac", "m4a", "aac", "ogg")),
    DOCUMENTS("Documents", "#35717F", Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "txt", "md", "csv", "pages", "key")),
    CODE("Code", "#567534", Set.of("java", "py", "js", "ts", "jsx", "tsx", "html", "css", "json", "xml", "sql", "c", "cpp", "h", "sh", "yml", "class", "ipynb")),
    ARCHIVES("Archives", "#8A6A1F", Set.of("zip", "rar", "7z", "gz", "tar", "jar", "dmg", "iso", "pkg")),
    OTHER("Other", "#7D8374", Set.of());

    private final String label;
    private final String color;
    private final Set<String> extensions;

    FileKind(String label, String color, Set<String> extensions) {
        this.label = label;
        this.color = color;
        this.extensions = extensions;
    }

    public String label() { return label; }

    public String color() { return color; }

    public static FileKind of(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0) return OTHER;
        String extension = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        for (FileKind kind : values()) {
            if (kind.extensions.contains(extension)) return kind;
        }
        return OTHER;
    }

    /** Total size of each kind of file inside a folder. */
    public static Map<FileKind, Long> sizesIn(FolderItem folder) {
        Map<FileKind, Long> sizes = new EnumMap<>(FileKind.class);
        folder.forEachFile(file -> sizes.merge(file.getKind(), file.getSize(), Long::sum));
        return sizes;
    }

    /** The kind that takes up the most space inside an item. */
    public static FileKind dominant(FSItem item) {
        if (item instanceof FileItem file) return file.getKind();
        return sizesIn((FolderItem) item).entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(OTHER);
    }
}
