package com.module.fileupload.validation;

import java.util.Set;

/**
 * Single source of truth for file upload constraints.
 * Mirrors the frontend file-upload.schema.ts exactly.
 */
public final class FileUploadConstraints {

    private FileUploadConstraints() {}

    public static final long MAX_FILE_SIZE = 100L * 1024 * 1024; // 100 MB

    public static final int MAX_FILES = 10;

    public static final Set<String> ALLOWED_MIMES = Set.of(
            // Images
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp",
            // Documents
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            // Spreadsheets
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            // Archives
            "application/zip",
            "application/x-zip-compressed",
            // Audio
            "audio/mpeg",
            "audio/wav",
            // Video
            "video/mp4",
            "video/quicktime",
            // Text
            "text/plain",
            "text/csv"
    );
}
