package com.module.fileupload.util;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Random;

/**
 * Disk operations: save, delete, resolve file paths.
 * Upload directory is configurable via file.upload-dir property.
 * Creates the upload directory on application startup if it does not exist.
 */
@Component
public class FileStorageUtil {

    private static final Logger log = LoggerFactory.getLogger(FileStorageUtil.class);
    private static final Random RANDOM = new Random();

    @Value("${file.upload-dir}")
    private String uploadDir;

    private Path uploadPath;

    @PostConstruct
    public void init() {
        uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadPath);
            log.info("Upload directory ready: {}", uploadPath);
        } catch (IOException e) {
            log.error("Could not create upload directory: {}", uploadPath, e);
            throw new RuntimeException("Could not create upload directory", e);
        }
    }

    /**
     * Generate a unique filename: timestamp-random.extension
     */
    public String generateUniqueFilename(String originalFilename) {
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        return System.currentTimeMillis() + "-" + Math.abs(RANDOM.nextInt(999999)) + extension;
    }

    /**
     * Save MultipartFile to disk with the given unique filename.
     * Returns the absolute path to the saved file.
     */
    public String save(MultipartFile file, String uniqueFilename) throws IOException {
        Path targetPath = uploadPath.resolve(uniqueFilename).normalize();
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return targetPath.toString();
    }

    /**
     * Delete a file from disk by absolute path.
     * Silently ignores if the file is missing (equivalent to MERN ENOENT handling).
     */
    public void delete(String absolutePath) {
        try {
            Path filePath = Paths.get(absolutePath);
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.warn("Failed to delete file from disk: {} — ignoring", absolutePath, e);
        }
    }

    /**
     * Resolve the Path for a file given its absolute path string.
     */
    public Path resolve(String absolutePath) {
        return Paths.get(absolutePath);
    }
}
