package com.module.fileupload.repository.postgresql;

import com.module.fileupload.exception.FileNotFoundException;
import com.module.fileupload.model.FileEntity;
import com.module.fileupload.model.FileRecord;
import com.module.fileupload.model.FileUploadData;
import com.module.fileupload.repository.FileRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * PostgreSQL adapter implementing the FileRepository interface.
 * Active only when spring.profiles.active=postgresql.
 * Hibernate ddl-auto=update creates the files table from @Entity annotation.
 */
@Component
@Profile("postgresql")
public class PgFileRepository implements FileRepository {

    private final SpringDataJpaFileRepository jpaRepo;

    public PgFileRepository(SpringDataJpaFileRepository jpaRepo) {
        this.jpaRepo = jpaRepo;
    }

    @Override
    public List<FileRecord> saveFiles(List<FileUploadData> files) {
        List<FileEntity> entities = new ArrayList<>();
        for (FileUploadData data : files) {
            FileEntity entity = new FileEntity();
            entity.setOriginalname(data.getOriginalname());
            entity.setFilename(data.getFilename());
            entity.setMimetype(data.getMimetype());
            entity.setSize(data.getSize());
            entity.setPath(data.getPath());
            entities.add(entity);
        }
        List<FileEntity> saved = jpaRepo.saveAll(entities);
        return saved.stream().map(FileEntity::toRecordWithoutPath).toList();
    }

    @Override
    public List<FileRecord> listFiles() {
        return jpaRepo.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(FileEntity::toRecordWithoutPath)
                .toList();
    }

    @Override
    public FileRecord getFileById(String id) {
        UUID uuid = parseUuid(id);
        FileEntity entity = jpaRepo.findById(uuid)
                .orElseThrow(() -> new FileNotFoundException("File not found"));
        return entity.toRecordWithPath();
    }

    @Override
    public FileRecord deleteFileById(String id) {
        UUID uuid = parseUuid(id);
        FileEntity entity = jpaRepo.findById(uuid)
                .orElseThrow(() -> new FileNotFoundException("File not found"));
        jpaRepo.delete(entity);
        return entity.toRecordWithPath();
    }

    @Override
    public List<FileRecord> deleteAllFiles() {
        List<FileEntity> all = jpaRepo.findAll();
        List<FileRecord> records = all.stream().map(FileEntity::toRecordWithPath).toList();
        jpaRepo.deleteAll();
        return records;
    }

    private UUID parseUuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new com.module.fileupload.exception.InvalidFileException(
                    "Invalid file ID format",
                    org.springframework.http.HttpStatus.BAD_REQUEST
            );
        }
    }
}
