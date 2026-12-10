package com.medicare.common.storage;

import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.config.MedicareProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class PhotoStorageService {

    private static final long MAX_BYTES = 2L * 1024L * 1024L;
    private final Path rootDir;

    public PhotoStorageService(MedicareProperties properties) {
        String configured = properties.storage() != null && properties.storage().path() != null
                ? properties.storage().path()
                : "./storage";
        this.rootDir = Paths.get(configured).toAbsolutePath().normalize().resolve("photos").normalize();
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new ApiException(ErrorCode.INVALID_FILE);
        }
        byte[] header = new byte[12];
        int read;
        try (InputStream is = file.getInputStream()) {
            read = is.readNBytes(header, 0, 12);
        } catch (IOException e) {
            throw new ApiException(ErrorCode.INVALID_FILE);
        }
        String ext = detectExtension(header, read);
        if (ext == null) {
            throw new ApiException(ErrorCode.INVALID_FILE);
        }
        try {
            Files.createDirectories(rootDir);
            String filename = UUID.randomUUID() + "." + ext;
            Path target = rootDir.resolve(filename).normalize();
            if (!target.startsWith(rootDir)) {
                throw new ApiException(ErrorCode.INVALID_FILE);
            }
            try (InputStream is = file.getInputStream()) {
                Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return filename;
        } catch (IOException e) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR);
        }
    }

    public StoredPhoto load(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        Path target = rootDir.resolve(filename).normalize();
        if (!target.startsWith(rootDir) || !Files.exists(target)) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        try {
            Resource resource = new UrlResource(target.toUri());
            MediaType mediaType = mediaTypeForFilename(filename);
            return new StoredPhoto(resource, mediaType);
        } catch (MalformedURLException e) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
    }

    public void deleteQuietly(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return;
        }
        Path target = rootDir.resolve(filename).normalize();
        if (target.startsWith(rootDir)) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
            }
        }
    }

    private String detectExtension(byte[] h, int n) {
        if (n >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (n >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return "png";
        }
        if (n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private MediaType mediaTypeForFilename(String filename) {
        if (filename.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (filename.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    public record StoredPhoto(Resource resource, MediaType mediaType) {}
}
