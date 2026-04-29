# Database Adapters — Adapter Pattern and Configuration Switching

> Documents the database abstraction layer: repository interface, three adapter
> implementations (MongoDB / PostgreSQL / SQL Server), schema equivalence,
> auto-creation rules, and zero-code-change switching via Spring profiles.

---

## Adapter Pattern Overview

The database layer is fully abstracted behind a single Java interface
(`FileRepository`). At runtime, Spring's profile mechanism activates exactly
one implementation bean. The service layer depends only on the interface —
it never knows or cares which database is behind it.

```
FileService
    │
    │  depends on (interface)
    ▼
FileRepository  ←── interface
    │
    ├── @Profile("mongodb")    → MongoFileRepository
    ├── @Profile("postgresql") → PgFileRepository
    └── @Profile("sqlserver")  → MssqlFileRepository
```

### MERN-to-Spring-Boot Mapping

| MERN Mechanism                          | Spring Boot Equivalent                                  |
|-----------------------------------------|---------------------------------------------------------|
| `DB_TYPE` env var in `.env`             | `spring.profiles.active` in `application.yml`           |
| `db/index.js` reads `DB_TYPE`, `require()`s adapter | Spring IoC container instantiates `@Profile` bean |
| Each adapter exports `{ connect, FileRepository }` | Each adapter is a `@Repository` `@Profile` class |
| `config/db.js` calls `connect()` on startup | Spring auto-configuration handles connection on boot |

---

## FileRepository Interface

Every adapter MUST implement this interface. The service layer calls only these methods.

### Method Signatures

| Method                                 | Returns               | Path Included? | Sort Order     |
|----------------------------------------|-----------------------|----------------|----------------|
| `saveFiles(List<FileUploadData>)`      | `List<FileRecord>`    | No             | Insertion order|
| `listFiles()`                          | `List<FileRecord>`    | No             | Newest first   |
| `getFileById(String id)`               | `FileRecord`          | Yes            | —              |
| `deleteFileById(String id)`            | `FileRecord`          | Yes            | —              |
| `deleteAllFiles()`                     | `List<FileRecord>`    | Yes            | —              |

### FileUploadData (Input DTO)

Carries metadata from `MultipartFile` plus the stored disk path. Passed from
service to repository after the file has been saved to disk.

| Field          | Type     | Description                                       |
|----------------|----------|---------------------------------------------------|
| `originalname` | String   | Original filename from browser (trimmed)           |
| `filename`     | String   | Server-generated unique filename                   |
| `mimetype`     | String   | MIME type string                                   |
| `size`         | Long     | File size in bytes                                 |
| `path`         | String   | Absolute disk path (stored in DB, never returned in API) |

### FileRecord (Output DTO)

Universal shape returned by every adapter method. Ensures the service and
controller always see the same object regardless of the database.

| Field          | Type     | Notes                                                         |
|----------------|----------|---------------------------------------------------------------|
| `id`           | String   | DB identifier cast to String (ObjectId / UUID)                |
| `originalname` | String   | Original filename from browser                                 |
| `filename`     | String   | Server-generated unique name                                   |
| `mimetype`     | String   | MIME type                                                      |
| `size`         | Long     | Bytes (JavaScript `Number` → Java `Long`)                      |
| `createdAt`    | String   | ISO 8601                                                       |
| `updatedAt`    | String   | ISO 8601                                                       |
| `path`         | String   | Present ONLY in `getFileById` and `deleteFileById/All` returns |

---

## Adapter Implementations

### MongoDB Adapter

**Class**: `repository/mongodb/MongoFileRepository.java`
**Profile**: `@Profile("mongodb")`
**Dependency**: Spring Data MongoDB

#### Connection

Spring Data MongoDB auto-connects using `spring.data.mongodb.uri` from
`application-mongodb.yml`. MongoDB auto-creates the database on first write —
no explicit creation logic needed.

#### Persistence Model — FileDocument

Uses `@Document(collection = "files")` annotation. Fields map directly
to the document structure. `@Id` generates an ObjectId automatically.

#### Method Behavior

| Method            | Implementation Detail                                                        |
|-------------------|------------------------------------------------------------------------------|
| `saveFiles`       | Inserts all documents → re-queries without `path` → returns FileRecord list  |
| `listFiles`       | Query all, sort by `createdAt` descending, exclude `path` from projection    |
| `getFileById`     | Query by ObjectId, include `path` → return FileRecord                        |
| `deleteFileById`  | Fetch with `path` → delete document → return FileRecord (with path)          |
| `deleteAllFiles`  | Fetch all with `path` → delete all → return FileRecord list (with paths)     |

#### Schema

| Field          | MongoDB Type | Notes                              |
|----------------|--------------|------------------------------------|
| `_id`          | ObjectId     | Auto-generated, mapped to `id` (String) |
| `originalname` | String       |                                    |
| `filename`     | String       | Unique index                       |
| `mimetype`     | String       |                                    |
| `size`         | NumberLong   |                                    |
| `path`         | String       | Excluded from public queries       |
| `createdAt`    | Date         | `@CreatedDate`                     |
| `updatedAt`    | Date         | `@LastModifiedDate`                |

---

### PostgreSQL Adapter

**Class**: `repository/postgresql/PgFileRepository.java`
**Profile**: `@Profile("postgresql")`
**Dependency**: Spring Data JPA + PostgreSQL driver

#### Connection

Spring auto-configures a HikariCP connection pool from `application-postgresql.yml`
properties (`spring.datasource.url`, `.username`, `.password`).

#### Database and Table Auto-Creation

| Concern              | Mechanism                                                                  |
|----------------------|----------------------------------------------------------------------------|
| Database creation    | PostgreSQL database must exist (create via init script or Docker compose)   |
| Table creation       | Hibernate `ddl-auto=update` auto-creates the `files` table from `@Entity`  |

In the MERN version, the adapter connects to the `postgres` system DB and
runs `CREATE DATABASE IF NOT EXISTS`. In Spring Boot, database creation is
typically handled outside the application (Docker, init scripts, or Flyway
migrations). Hibernate handles the table DDL.

#### Persistence Model — FileEntity (shared with SQL Server)

Uses `@Entity` and `@Table(name = "files")` annotations. The same entity class
serves both PostgreSQL and SQL Server — Hibernate's dialect handles type differences.

#### Table Schema

| Column         | PostgreSQL Type                     | Constraint               |
|----------------|-------------------------------------|--------------------------|
| `id`           | UUID DEFAULT gen_random_uuid()      | PRIMARY KEY              |
| `originalname` | VARCHAR(255)                        | NOT NULL                 |
| `filename`     | VARCHAR(255)                        | NOT NULL, UNIQUE         |
| `mimetype`     | VARCHAR(100)                        | NOT NULL                 |
| `size`         | BIGINT                              | NOT NULL                 |
| `path`         | VARCHAR(500)                        | NOT NULL                 |
| `created_at`   | TIMESTAMPTZ DEFAULT NOW()           |                          |
| `updated_at`   | TIMESTAMPTZ DEFAULT NOW()           |                          |

#### Column Name Mapping

JPA `@Column(name = "created_at")` on the `createdAt` Java field ensures
the snake_case DB column maps to camelCase in the FileRecord DTO. This
mirrors the MERN adapter's manual `created_at → createdAt` mapping.

#### Method Behavior

| Method            | Implementation Detail                                                       |
|-------------------|-----------------------------------------------------------------------------|
| `saveFiles`       | `repository.saveAll(entities)` → map to FileRecord without path             |
| `listFiles`       | `findAllByOrderByCreatedAtDesc()` → map to FileRecord without path          |
| `getFileById`     | `findById(UUID)` → map to FileRecord WITH path; throw 404 if missing        |
| `deleteFileById`  | Fetch entity → delete → return FileRecord WITH path                         |
| `deleteAllFiles`  | Fetch all → delete all → return FileRecord list WITH paths                  |

---

### SQL Server Adapter

**Class**: `repository/sqlserver/MssqlFileRepository.java`
**Profile**: `@Profile("sqlserver")`
**Dependency**: Spring Data JPA + `mssql-jdbc` driver

#### Connection

Spring auto-configures from `application-sqlserver.yml`. Uses `mssql-jdbc` driver
with connection URL format: `jdbc:sqlserver://host:port;databaseName=...;encrypt=false`.

#### Database and Table Auto-Creation

| Concern              | Mechanism                                                                  |
|----------------------|----------------------------------------------------------------------------|
| Database creation    | SQL Server database must exist (create via init script or Docker compose)   |
| Table creation       | Hibernate `ddl-auto=update` auto-creates the `files` table from `@Entity`  |

#### Persistence Model — FileEntity (shared with PostgreSQL)

The same `FileEntity` class is used. Hibernate's SQL Server dialect automatically
translates Java types to the correct SQL Server types.

#### Table Schema

| Column         | SQL Server Type                         | Constraint               |
|----------------|-----------------------------------------|--------------------------|
| `id`           | UNIQUEIDENTIFIER DEFAULT NEWID()        | PRIMARY KEY              |
| `originalname` | NVARCHAR(255)                           | NOT NULL                 |
| `filename`     | NVARCHAR(255)                           | NOT NULL, UNIQUE         |
| `mimetype`     | NVARCHAR(100)                           | NOT NULL                 |
| `size`         | BIGINT                                  | NOT NULL                 |
| `path`         | NVARCHAR(500)                           | NOT NULL                 |
| `created_at`   | DATETIME2 DEFAULT GETUTCDATE()          |                          |
| `updated_at`   | DATETIME2 DEFAULT GETUTCDATE()          |                          |

#### Method Behavior

Identical to PostgreSQL adapter — same JPA repository, same entity mapping,
different dialect. Hibernate handles the SQL differences transparently.

---

## Schema Equivalence Across Databases

| Logical Field  | MongoDB              | PostgreSQL                         | SQL Server                         |
|----------------|----------------------|------------------------------------|------------------------------------|
| id             | ObjectId             | UUID (gen_random_uuid())           | UNIQUEIDENTIFIER (NEWID())         |
| originalname   | String               | VARCHAR(255) NOT NULL              | NVARCHAR(255) NOT NULL             |
| filename       | String (unique index)| VARCHAR(255) NOT NULL UNIQUE       | NVARCHAR(255) NOT NULL UNIQUE      |
| mimetype       | String               | VARCHAR(100) NOT NULL              | NVARCHAR(100) NOT NULL             |
| size           | NumberLong           | BIGINT NOT NULL                    | BIGINT NOT NULL                    |
| path           | String               | VARCHAR(500) NOT NULL              | NVARCHAR(500) NOT NULL             |
| createdAt      | Date                 | TIMESTAMPTZ DEFAULT NOW()          | DATETIME2 DEFAULT GETUTCDATE()     |
| updatedAt      | Date                 | TIMESTAMPTZ DEFAULT NOW()          | DATETIME2 DEFAULT GETUTCDATE()     |

---

## Configuration Switching (Zero Code Changes)

### Spring Profile Activation

Database is selected by setting `spring.profiles.active` in `application.yml`:

```
spring.profiles.active=mongodb
```

Or via command-line argument:

```
java -jar fileupload.jar --spring.profiles.active=postgresql
```

Or via environment variable:

```
SPRING_PROFILES_ACTIVE=sqlserver java -jar fileupload.jar
```

### Profile-Specific Configuration Files

Each profile loads its own YAML file that contains only connection details:

#### application-mongodb.yml

```
spring:
  data:
    mongodb:
      uri: mongodb://localhost:27017/file_upload_mongo
```

#### application-postgresql.yml

```
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/file_upload_pg
    username: postgres
    password: password
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    database-platform: org.hibernate.dialect.PostgreSQLDialect
```

#### application-sqlserver.yml

```
spring:
  datasource:
    url: jdbc:sqlserver://localhost:1433;databaseName=file_upload_mssql;encrypt=false
    username: sa
    password: <password>
    driver-class-name: com.microsoft.sqlserver.jdbc.SQLServerDriver
  jpa:
    hibernate:
      ddl-auto: update
    database-platform: org.hibernate.dialect.SQLServerDialect
```

### Common Configuration — application.yml

Shared settings that apply regardless of the active database:

```
server:
  port: 8080

file:
  upload-dir: ./uploads

spring:
  servlet:
    multipart:
      max-file-size: 100MB
      max-request-size: 1000MB

app:
  cors:
    allowed-origin: http://localhost:5173
  rate-limit:
    upload:
      max-requests: 20
      window-minutes: 15
```

---

## Adapter Responsibility Boundaries

| Concern                          | Controller | Service | Repository Interface | Adapter Impl |
|----------------------------------|------------|---------|----------------------|---------------|
| HTTP request/response shaping    | ✅          | ❌       | ❌                    | ❌             |
| Business logic                   | ❌          | ✅       | ❌                    | ❌             |
| Disk file operations (save/delete)| ❌         | ✅       | ❌                    | ❌             |
| DB connection lifecycle          | ❌          | ❌       | ❌                    | ✅             |
| Auto-create table if missing     | ❌          | ❌       | ❌                    | ✅             |
| SQL / query / ODM logic          | ❌          | ❌       | ❌                    | ✅             |
| Entity ↔ FileRecord mapping      | ❌          | ❌       | ❌                    | ✅             |
| Excluding `path` from outputs    | ❌          | ❌       | ❌                    | ✅             |

---

## Build Dependencies

### Maven/Gradle Dependencies (All Three Drivers Included)

| Dependency                        | Group ID                          | Purpose                |
|-----------------------------------|-----------------------------------|------------------------|
| `spring-boot-starter-data-mongodb`| `org.springframework.boot`        | MongoDB adapter        |
| `spring-boot-starter-data-jpa`   | `org.springframework.boot`        | JPA for SQL adapters   |
| `postgresql`                      | `org.postgresql`                  | PostgreSQL JDBC driver |
| `mssql-jdbc`                      | `com.microsoft.sqlserver`         | SQL Server JDBC driver |
| `spring-boot-starter-web`        | `org.springframework.boot`        | REST API               |
| `spring-boot-starter-validation` | `org.springframework.boot`        | Bean validation        |

All three database drivers are included as dependencies. Only the profile-activated
adapter actually connects at runtime. Unused drivers remain dormant.

---

## Verification Checklist

After switching profiles, the server MUST:

1. Connect to the target database without manual setup
2. Auto-create the `files` table/collection if it does not exist (Hibernate DDL / MongoDB auto-create)
3. Start without errors
4. Accept file uploads immediately after startup
5. Return FileRecord objects in the exact universal shape from all five repository methods
6. Never include `path` in `saveFiles()` or `listFiles()` returns
7. Return `path` only from `getFileById()`, `deleteFileById()`, and `deleteAllFiles()`
