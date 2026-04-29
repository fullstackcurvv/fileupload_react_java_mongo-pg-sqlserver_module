package com.module.fileupload.model;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * MongoDB document for the files collection.
 * Used only by the MongoDB adapter.
 */
@Document(collection = "files")
public class FileDocument {

    @Id
    private String id;

    @Field
    private String originalname;

    @Indexed(unique = true)
    @Field
    private String filename;

    @Field
    private String mimetype;

    @Field
    private Long size;

    @Field
    private String path;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public FileDocument() {}

    // Convert to FileRecord WITHOUT path
    public FileRecord toRecordWithoutPath() {
        return FileRecord.withoutPath(
                id,
                originalname,
                filename,
                mimetype,
                size,
                createdAt != null ? createdAt.toString() : null,
                updatedAt != null ? updatedAt.toString() : null
        );
    }

    // Convert to FileRecord WITH path
    public FileRecord toRecordWithPath() {
        return FileRecord.withPath(
                id,
                originalname,
                filename,
                mimetype,
                size,
                createdAt != null ? createdAt.toString() : null,
                updatedAt != null ? updatedAt.toString() : null,
                path
        );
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

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
