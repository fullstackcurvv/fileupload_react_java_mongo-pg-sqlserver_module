package com.module.fileupload.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@Configuration
@Profile("mongodb")
@EnableMongoAuditing
@EnableMongoRepositories(basePackages = "com.module.fileupload.repository.mongodb")
public class MongoConfig {
}
