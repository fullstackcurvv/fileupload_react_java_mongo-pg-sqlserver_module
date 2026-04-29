package com.module.fileupload.exception;

/**
 * Thrown when a file record is not found in the database or on disk.
 * Maps to HTTP 404.
 */
public class FileNotFoundException extends RuntimeException {

    public FileNotFoundException(String message) {
        super(message);
    }
}
