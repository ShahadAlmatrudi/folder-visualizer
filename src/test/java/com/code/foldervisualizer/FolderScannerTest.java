package com.code.foldervisualizer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FolderScannerTest {
    @TempDir
    Path temp;

    @Test
    void addsUpNestedFoldersAndSortsByLargest() throws IOException {
        Files.createDirectories(temp.resolve("a/b"));
        Files.write(temp.resolve("small.txt"), new byte[10]);
        Files.write(temp.resolve("a/photo.JPG"), new byte[300]);
        Files.write(temp.resolve("a/b/deep.mp4"), new byte[500]);

        FolderItem root = new FolderScanner().scan(temp);
        assertEquals(810, root.getSize());
        assertEquals(3, root.countFiles());
        assertEquals("a", root.getChildren().get(0).getName());
        assertEquals("deep.mp4", root.largestFiles(1).get(0).getName());
        assertEquals(300L, FileKind.sizesIn(root).get(FileKind.IMAGES));
    }

    @Test
    void doesNotFollowLinksThatLoop() throws IOException {
        Files.write(temp.resolve("file.bin"), new byte[20]);
        Files.createSymbolicLink(temp.resolve("loop"), temp);
        assertEquals(20, new FolderScanner().scan(temp).getSize());
    }

    @Test
    void canBeCancelled() throws IOException {
        Files.write(temp.resolve("file.bin"), new byte[1]);
        FolderScanner scanner = new FolderScanner(files -> { }, () -> true);
        assertThrows(CancellationException.class, () -> scanner.scan(temp));
    }
}
