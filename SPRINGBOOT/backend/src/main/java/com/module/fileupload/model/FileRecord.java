package com.module.fileupload.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Universal DTO returned by all database adapters.
 * Same shape regardless of which database is active.
 * {@code path} is ONLY present in getFileById/deleteFileById/deleteAllFiles returns.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FileRecord {

    private String id;
    private String originalname;
    private String filename;
    private String mimetype;
    private Long size;
    private String createdAt;
    private String updatedAt;
    private String path; // internal only — never included in API responses

    public FileRecord() {}

    public FileRecord(String id, String originalname, String filename, String mimetype,
                      Long size, String createdAt, String updatedAt, String path) {
        this.id = id;
        this.originalname = originalname;
        this.filename = filename;
        this.mimetype = mimetype;
        this.size = size;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.path = path;
    }

    /** Factory — without path (for saveFiles / listFiles returns) */
    public static FileRecord withoutPath(String id, String originalname, String filename,
                                         String mimetype, Long size, String createdAt, String updatedAt) {
        return new FileRecord(id, originalname, filename, mimetype, size, createdAt, updatedAt, null);
    }

    /** Factory — with path (for getFileById / deleteFileById / deleteAllFiles returns) */
    public static FileRecord withPath(String id, String originalname, String filename,
                                      String mimetype, Long size, String createdAt, String updatedAt, String path) {
        return new FileRecord(id, originalname, filename, mimetype, size, createdAt, updatedAt, path);
    }

    // Getters and setters

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getOriginalname() { return originalname; }
    public void setOriginalname(String originalname) { this.originalname = originalname; }

    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }

    public String getMimetype() { return mimetype; }
    public void setMimetype(String mimetype) { this.mimetype = mimetype; }

    public Long getSize() { return size; }
    public void setSize(Long size) { this.size = size; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
}
