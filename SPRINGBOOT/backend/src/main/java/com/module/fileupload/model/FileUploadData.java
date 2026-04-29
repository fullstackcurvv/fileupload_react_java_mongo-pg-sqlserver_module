package com.module.fileupload.model;

/**
 * Internal DTO carrying metadata from MultipartFile plus the stored disk path.
 * Passed from service to repository after the file has been saved to disk.
 */
public class FileUploadData {

    private final String originalname;
    private final String filename;
    private final String mimetype;
    private final Long size;
    private final String path;

    public FileUploadData(String originalname, String filename, String mimetype, Long size, String path) {
        this.originalname = originalname;
        this.filename = filename;
        this.mimetype = mimetype;
        this.size = size;
        this.path = path;
    }

    public String getOriginalname() { return originalname; }
    public String getFilename() { return filename; }
    public String getMimetype() { return mimetype; }
    public Long getSize() { return size; }
    public String getPath() { return path; }
}
