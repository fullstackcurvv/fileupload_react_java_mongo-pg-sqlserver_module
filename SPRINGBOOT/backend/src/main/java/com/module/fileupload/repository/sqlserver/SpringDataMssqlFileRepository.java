package com.module.fileupload.repository.sqlserver;

import com.module.fileupload.model.FileEntity;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA interface for FileEntity (SQL Server).
 * Active only when the "sqlserver" profile is enabled.
 * Hibernate ddl-auto=update creates the files table automatically.
 */
@Repository
@Profile("sqlserver")
public interface SpringDataMssqlFileRepository extends JpaRepository<FileEntity, UUID> {

    List<FileEntity> findAllByOrderByCreatedAtDesc();
}
