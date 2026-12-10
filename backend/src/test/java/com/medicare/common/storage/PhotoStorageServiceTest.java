package com.medicare.common.storage;

import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.config.MedicareProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhotoStorageServiceTest {

    @TempDir
    Path tempDir;

    private PhotoStorageService createService() {
        MedicareProperties props = new MedicareProperties(
                null, null, null,
                new MedicareProperties.Storage(tempDir.toString()),
                null, null, null, null, null, null
        );
        return new PhotoStorageService(props);
    }

    @Test
    void storesValidPngAndBlocksPathTraversal() {
        PhotoStorageService storage = createService();
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", pngHeader);

        String saved = storage.store(file);
        assertTrue(saved.endsWith(".png"));

        PhotoStorageService.StoredPhoto loaded = storage.load(saved);
        assertTrue(loaded.resource().exists());
        assertEquals("image/png", loaded.mediaType().toString());

        ApiException traversal = assertThrows(ApiException.class, () -> storage.load("../secret.png"));
        assertEquals(ErrorCode.NOT_FOUND, traversal.getErrorCode());

        storage.deleteQuietly(saved);
        assertThrows(ApiException.class, () -> storage.load(saved));
    }

    @Test
    void rejectsSpoofedNonImagePayload() {
        PhotoStorageService storage = createService();
        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "fake.jpg", "image/jpeg", "<html><script>alert(1)</script></html>".getBytes());

        ApiException ex = assertThrows(ApiException.class, () -> storage.store(spoofed));
        assertEquals(ErrorCode.INVALID_FILE, ex.getErrorCode());
    }
}
