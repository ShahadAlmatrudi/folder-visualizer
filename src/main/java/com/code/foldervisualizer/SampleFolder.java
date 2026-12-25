package com.code.foldervisualizer;

import java.nio.file.Path;

/** A made-up folder, so the app can be tried and photographed without showing anyone's real files. */
public final class SampleFolder {
    private static final long MB = 1024 * 1024;

    private SampleFolder() { }

    public static FolderItem create() {
        Path home = Path.of("Sample folder");
        FolderItem root = new FolderItem(home);

        FolderItem videos = folder(root, "Videos");
        file(videos, "campus-tour.mp4", 1480 * MB);
        file(videos, "project-demo.mov", 860 * MB);
        file(videos, "lecture-recording.mp4", 640 * MB);

        FolderItem photos = folder(root, "Photos");
        FolderItem trip = folder(photos, "Al Ula trip");
        for (int i = 1; i <= 24; i++) file(trip, String.format("photo-%02d.jpg", i), (6 + i % 7) * MB);
        FolderItem design = folder(photos, "Design");
        file(design, "poster.psd", 410 * MB);
        file(design, "logo.svg", MB / 4);

        FolderItem university = folder(root, "University");
        file(university, "software-design.pdf", 96 * MB);
        file(university, "database-notes.pdf", 58 * MB);
        file(university, "statistics.xlsx", 22 * MB);
        FolderItem code = folder(university, "Projects");
        file(code, "Main.java", 48 * 1024);
        file(code, "schema.sql", 31 * 1024);
        file(code, "analysis.ipynb", 74 * MB);

        FolderItem music = folder(root, "Music");
        for (int i = 1; i <= 12; i++) file(music, String.format("track-%02d.mp3", i), (7 + i % 5) * MB);

        FolderItem downloads = folder(root, "Downloads");
        file(downloads, "installer.dmg", 720 * MB);
        file(downloads, "dataset.zip", 390 * MB);
        file(downloads, "readme.txt", 4 * 1024);

        file(root, "backup.tar", 280 * MB);
        root.calculateSize();
        return root;
    }

    private static FolderItem folder(FolderItem parent, String name) {
        FolderItem folder = new FolderItem(parent.getPath().resolve(name));
        parent.addChild(folder);
        return folder;
    }

    private static void file(FolderItem parent, String name, long bytes) {
        parent.addChild(new FileItem(parent.getPath().resolve(name), bytes));
    }
}
