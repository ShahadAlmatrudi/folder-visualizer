package com.code.foldervisualizer;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;

/**
 * Reads a folder from disk into the FSItem structure.
 * It only reads names and sizes, never file contents, and does not follow symbolic links,
 * so a link that points back to its own parent cannot loop forever.
 */
public final class FolderScanner {
    private final LongConsumer onProgress;
    private final BooleanSupplier isCancelled;
    private long filesFound;
    private long unreadable;

    public FolderScanner() {
        this(files -> { }, () -> false);
    }

    public FolderScanner(LongConsumer onProgress, BooleanSupplier isCancelled) {
        this.onProgress = onProgress;
        this.isCancelled = isCancelled;
    }

    public FolderItem scan(Path folder) {
        filesFound = 0;
        unreadable = 0;
        FolderItem root = read(folder);
        root.calculateSize();
        onProgress.accept(filesFound);
        return root;
    }

    /** Items skipped in the last scan because the system did not allow reading them. */
    public long getUnreadableCount() { return unreadable; }

    private FolderItem read(Path path) {
        FolderItem folder = new FolderItem(path);
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(path)) {
            for (Path entry : entries) {
                if (isCancelled.getAsBoolean()) throw new CancellationException();
                addEntry(folder, entry);
            }
        } catch (IOException | DirectoryIteratorException | SecurityException e) {
            unreadable++;
        }
        return folder;
    }

    private void addEntry(FolderItem folder, Path entry) {
        try {
            BasicFileAttributes info =
                    Files.readAttributes(entry, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (info.isDirectory()) {
                folder.addChild(read(entry));
            } else if (info.isRegularFile()) {
                folder.addChild(new FileItem(entry, info.size()));
                if (++filesFound % 250 == 0) onProgress.accept(filesFound);
            }
        } catch (IOException | SecurityException e) {
            unreadable++;
        }
    }
}
