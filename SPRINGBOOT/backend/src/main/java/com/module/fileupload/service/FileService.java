package com.module.fileupload.service;

import com.module.fileupload.exception.InvalidFileException;
import com.module.fileupload.model.FileRecord;
import com.module.fileupload.model.FileUploadData;
import com.module.fileupload.repository.FileRepository;
import com.module.fileupload.util.FileStorageUtil;
import com.module.fileupload.validation.FileUploadConstraints;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Business logic layer — calls FileRepository interface and FileStorageUtil for disk operations.
 * NEVER imports any database-specific class.
 * NEVER returns the path field to the controller.
 */
@Service
public class FileService {

    private static final Logger log = LoggerFactory.getLogger(FileService.class);

    private final FileRepository fileRepository;
    private final FileStorageUtil fileStorageUtil;

    public FileService(FileRepository fileRepository, FileStorageUtil fileStorageUtil) {
        this.fileRepository = fileRepository;
        this.fileStorageUtil = fileStorageUtil;
    }

    /**
     * Upload files: validate MIME → save to disk → save metadata to DB → return FileRecords (no path).
     */
    public List<FileRecord> uploadFiles(MultipartFile[] files) {
        if (files == null || files.length == 0) {
            throw new InvalidFileException("No files provided", HttpStatus.BAD_REQUEST);
        }
        if (files.length > FileUploadConstraints.MAX_FILES) {
            throw new InvalidFileException("Too many files (maximum " + FileUploadConstraints.MAX_FILES + ")", HttpStatus.BAD_REQUEST);
        }

        List<FileUploadData> uploadDataList = new ArrayList<>();

        for (MultipartFile file : files) {
            // Validate MIME type
            String contentType = file.getContentType();
            if (contentType == null || !FileUploadConstraints.ALLOWED_MIMES.contains(contentType)) {
                throw new InvalidFileException("File type not allowed", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
            }

            // Generate unique filename and save to disk
            String originalFilename = file.getOriginalFilename() != null
                    ? file.getOriginalFilename().trim()
                    : "unnamed";
            String uniqueFilename = fileStorageUtil.generateUniqueFilename(originalFilename);

            String savedPath;
            try {
                savedPath = fileStorageUtil.save(file, uniqueFilename);
            } catch (IOException e) {
                log.error("Failed to save file to disk: {}", originalFilename, e);
                throw new RuntimeException("Failed to save file to disk", e);
            }

            uploadDataList.add(new FileUploadData(
                    originalFilename,
                    uniqueFilename,
                    contentType,
                    file.getSize(),
                    savedPath
            ));
        }

        return fileRepository.saveFiles(uploadDataList);
    }

    /**
     * List all files, newest first. Path is excluded.
     */
    public List<FileRecord> listFiles() {
        return fileRepository.listFiles();
    }

    /**
     * Get file by ID — returns FileRecord WITH path for controller to stream.
     * Path is internal only — controller must not expose it in the response body.
     */
    public FileRecord downloadFile(String id) {
        return fileRepository.getFileById(id);
    }

    /**
     * Delete a single file: remove from DB → delete from disk.
     */
    public void deleteFileById(String id) {
        FileRecord record = fileRepository.deleteFileById(id);
        if (record.getPath() != null) {
            fileStorageUtil.delete(record.getPath());
        }
    }

    /**
     * Delete all files: remove all from DB → delete each from disk.
     */
    public void deleteAllFiles() {
        List<FileRecord> records = fileRepository.deleteAllFiles();
        for (FileRecord record : records) {
            if (record.getPath() != null) {
                fileStorageUtil.delete(record.getPath());
            }
        }
    }
}
