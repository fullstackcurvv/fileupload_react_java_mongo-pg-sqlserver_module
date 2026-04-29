package com.module.fileupload.repository.mongodb;

import com.module.fileupload.exception.FileNotFoundException;
import com.module.fileupload.model.FileDocument;
import com.module.fileupload.model.FileRecord;
import com.module.fileupload.model.FileUploadData;
import com.module.fileupload.repository.FileRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB adapter implementing the FileRepository interface.
 * Active only when spring.profiles.active=mongodb.
 * MongoDB auto-creates the database on first write — no explicit creation needed.
 */
@Component
@Profile("mongodb")
public class MongoFileRepository implements FileRepository {

    private final SpringDataMongoFileRepository mongoRepo;

    public MongoFileRepository(SpringDataMongoFileRepository mongoRepo) {
        this.mongoRepo = mongoRepo;
    }

    @Override
    public List<FileRecord> saveFiles(List<FileUploadData> files) {
        List<FileDocument> documents = new ArrayList<>();
        for (FileUploadData data : files) {
            FileDocument doc = new FileDocument();
            doc.setOriginalname(data.getOriginalname());
            doc.setFilename(data.getFilename());
            doc.setMimetype(data.getMimetype());
            doc.setSize(data.getSize());
            doc.setPath(data.getPath());
            documents.add(doc);
        }
        List<FileDocument> saved = mongoRepo.saveAll(documents);
        return saved.stream().map(FileDocument::toRecordWithoutPath).toList();
    }

    @Override
    public List<FileRecord> listFiles() {
        return mongoRepo.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(FileDocument::toRecordWithoutPath)
                .toList();
    }

    @Override
    public FileRecord getFileById(String id) {
        FileDocument doc = mongoRepo.findById(id)
                .orElseThrow(() -> new FileNotFoundException("File not found"));
        return doc.toRecordWithPath();
    }

    @Override
    public FileRecord deleteFileById(String id) {
        FileDocument doc = mongoRepo.findById(id)
                .orElseThrow(() -> new FileNotFoundException("File not found"));
        mongoRepo.deleteById(id);
        return doc.toRecordWithPath();
    }

    @Override
    public List<FileRecord> deleteAllFiles() {
        List<FileDocument> all = mongoRepo.findAll();
        List<FileRecord> records = all.stream().map(FileDocument::toRecordWithPath).toList();
        mongoRepo.deleteAll();
        return records;
    }
}
