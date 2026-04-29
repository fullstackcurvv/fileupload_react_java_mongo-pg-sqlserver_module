package com.module.fileupload.repository.mongodb;

import com.module.fileupload.model.FileDocument;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data MongoDB interface for CRUD operations on FileDocument.
 * Active only when the "mongodb" profile is enabled.
 */
@Repository
@Profile("mongodb")
public interface SpringDataMongoFileRepository extends MongoRepository<FileDocument, String> {

    List<FileDocument> findAllByOrderByCreatedAtDesc();
}
