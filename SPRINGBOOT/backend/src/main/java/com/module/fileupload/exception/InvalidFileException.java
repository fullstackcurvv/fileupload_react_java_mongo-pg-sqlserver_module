package com.module.fileupload.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown for file validation errors: no files, too many files, bad MIME, bad ID format.
 * Carries the HTTP status to use (400, 413, 415).
 */
public class InvalidFileException extends RuntimeException {

    private final HttpStatus status;

    public InvalidFileException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
