package com.module.fileupload.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@Profile({"postgresql", "sqlserver"})
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = {
        "com.module.fileupload.repository.postgresql",
        "com.module.fileupload.repository.sqlserver"
})
public class JpaConfig {
}
