package com.module.fileupload.repository.postgresql;

import com.module.fileupload.model.FileEntity;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA interface for FileEntity.
 * Active only when the "postgresql" profile is enabled.
 * Hibernate ddl-auto=update creates the files table automatically.
 */
@Repository
@Profile("postgresql")
public interface SpringDataJpaFileRepository extends JpaRepository<FileEntity, UUID> {

    List<FileEntity> findAllByOrderByCreatedAtDesc();
}
