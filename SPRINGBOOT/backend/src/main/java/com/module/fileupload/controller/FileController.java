package com.module.fileupload.controller;

import com.module.fileupload.dto.ApiResponse;
import com.module.fileupload.model.FileRecord;
import com.module.fileupload.service.FileService;
import com.module.fileupload.util.FileStorageUtil;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.List;

/**
 * REST endpoints for the File Upload module.
 * Thin controller — no business logic. Delegates everything to FileService.
 * All endpoints are mounted at /api/files.
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService fileService;
    private final FileStorageUtil fileStorageUtil;

    public FileController(FileService fileService, FileStorageUtil fileStorageUtil) {
        this.fileService = fileService;
        this.fileStorageUtil = fileStorageUtil;
    }

    /**
     * POST /api/files/upload — Upload 1–10 files (multipart/form-data, field: "files")
     * Returns 201 Created with list of FileRecords (path excluded).
     */
    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<List<FileRecord>>> uploadFiles(
            @RequestParam("files") MultipartFile[] files) {
        List<FileRecord> records = fileService.uploadFiles(files);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(records));
    }

    /**
     * GET /api/files — List all files (newest first, path excluded).
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<FileRecord>>> listFiles() {
        List<FileRecord> records = fileService.listFiles();
        return ResponseEntity.ok(ApiResponse.success(records));
    }

    /**
     * GET /api/files/{id}/download — Stream file as binary attachment.
     * Content-Disposition: attachment; filename="originalname"
     * Path is never sent in the response body or headers.
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadFile(@PathVariable String id) {
        FileRecord record = fileService.downloadFile(id);
        Path filePath = fileStorageUtil.resolve(record.getPath());

        Resource resource;
        try {
            resource = new UrlResource(filePath.toUri());
        } catch (MalformedURLException e) {
            throw new com.module.fileupload.exception.FileNotFoundException("File not found");
        }

        if (!resource.exists()) {
            throw new com.module.fileupload.exception.FileNotFoundException("File not found");
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(record.getMimetype()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + record.getOriginalname() + "\"")
                .body(resource);
    }

    /**
     * DELETE /api/files/{id} — Delete a single file (DB record + disk file).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteFile(@PathVariable String id) {
        fileService.deleteFileById(id);
        return ResponseEntity.ok(ApiResponse.successMessage("File deleted"));
    }

    /**
     * DELETE /api/files — Delete all files (all DB records + all disk files).
     */
    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> deleteAllFiles() {
        fileService.deleteAllFiles();
        return ResponseEntity.ok(ApiResponse.successMessage("All files deleted"));
    }
}
