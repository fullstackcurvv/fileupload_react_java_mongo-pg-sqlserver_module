package com.module.fileupload.repository;

import com.module.fileupload.model.FileRecord;
import com.module.fileupload.model.FileUploadData;

import java.util.List;

/**
 * Adapter contract — every database implementation must implement this interface.
 * The service layer calls only these methods — it never knows which DB is active.
 *
 * <p>Path handling rules:</p>
 * <ul>
 *   <li>{@code saveFiles} — returns FileRecords WITHOUT path</li>
 *   <li>{@code listFiles} — returns FileRecords WITHOUT path, newest first</li>
 *   <li>{@code getFileById} — returns FileRecord WITH path</li>
 *   <li>{@code deleteFileById} — returns FileRecord WITH path</li>
 *   <li>{@code deleteAllFiles} — returns FileRecords WITH paths</li>
 * </ul>
 */
public interface FileRepository {

    List<FileRecord> saveFiles(List<FileUploadData> files);

    List<FileRecord> listFiles();

    FileRecord getFileById(String id);

    FileRecord deleteFileById(String id);

    List<FileRecord> deleteAllFiles();
}
