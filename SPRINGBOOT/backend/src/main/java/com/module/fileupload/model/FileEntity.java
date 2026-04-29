package com.module.fileupload.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for SQL databases (PostgreSQL and SQL Server).
 * Hibernate dialect handles type differences automatically.
 */
@Entity
@Table(name = "files")
public class FileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 255)
    private String originalname;

    @Column(nullable = false, unique = true, length = 255)
    private String filename;

    @Column(nullable = false, length = 100)
    private String mimetype;

    @Column(nullable = false)
    private Long size;

    @Column(nullable = false, length = 500)
    private String path;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    public FileEntity() {}

    // Convenience: convert to FileRecord WITHOUT path
    public FileRecord toRecordWithoutPath() {
        return FileRecord.withoutPath(
                id.toString(),
                originalname,
                filename,
                mimetype,
                size,
                createdAt != null ? createdAt.toString() : null,
                updatedAt != null ? updatedAt.toString() : null
        );
    }

    // Convenience: convert to FileRecord WITH path
    public FileRecord toRecordWithPath() {
        return FileRecord.withPath(
                id.toString(),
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

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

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
