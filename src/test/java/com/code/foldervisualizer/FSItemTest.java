package com.code.foldervisualizer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FSItemTest {

    @Test
    void formatsSizes() {
        assertEquals("512 B", FSItem.formatSize(512));
        assertEquals("1.5 KB", FSItem.formatSize(1536));
        assertEquals("2.0 GB", FSItem.formatSize(2L * 1024 * 1024 * 1024));
    }

    @Test
    void recognisesKindsOfFiles() {
        assertEquals(FileKind.DOCUMENTS, FileKind.of("Report.PDF"));
        assertEquals(FileKind.OTHER, FileKind.of(".gitignore"));
        assertEquals(FileKind.OTHER, FileKind.of("LICENSE"));
    }
}
