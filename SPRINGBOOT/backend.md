# Backend — Spring Boot Layers and Responsibilities

> Detailed breakdown of each backend layer in the Spring Boot File Upload module.
> Maps directly from the MERN clean architecture (routes → controllers → services → adapters)
> to Spring Boot equivalents.

---

## Layer Overview

```
HTTP Request
    │
    ▼
┌─────────────────────────────────────────────────┐
│  Controller Layer                                │
│  FileController.java (@RestController)           │
│  - Receives HTTP requests                        │
│  - Extracts MultipartFile[], path variables       │
│  - Delegates to service                          │
│  - Returns ApiResponse<T> envelope               │
│  - NO business logic                             │
└──────────────────┬──────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────┐
│  Service Layer                                   │
│  FileService.java (@Service)                     │
│  - Business logic owner                          │
│  - Calls FileRepository interface only           │
│  - Handles disk file operations (save/delete)    │
│  - Maps exceptions to domain errors              │
│  - NEVER imports DB-specific classes              │
└──────────────────┬──────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────┐
│  Repository Layer (Interface)                    │
│  FileRepository.java (interface)                 │
│  - Contract for all database adapters            │
│  - Five methods: save, list, getById, delete,    │
│    deleteAll                                     │
│  - Returns FileRecord DTOs (universal shape)     │
└──────────────────┬──────────────────────────────┘
                   │
        ┌──────────┼──────────┐
        ▼          ▼          ▼
    MongoDB    PostgreSQL  SQL Server
    Adapter     Adapter     Adapter
```

---

## 1. Controller Layer

**File**: `controller/FileController.java`

**MERN equivalent**: `routes/file.routes.js` + `controllers/file.controller.js` combined

**Responsibility**: Thin HTTP interface — receives requests, delegates to service, shapes responses.

### Annotations and Mounting

The controller is annotated with `@RestController` and `@RequestMapping("/api/files")`,
which maps to the same base path as the MERN `router.use('/api/files', fileRoutes)`.

### Endpoint Methods

| Method Signature                          | HTTP                   | Delegates to                      |
|-------------------------------------------|------------------------|-----------------------------------|
| `uploadFiles(MultipartFile[] files)`      | `POST /upload`         | `fileService.uploadFiles(files)`  |
| `listFiles()`                             | `GET /`                | `fileService.listFiles()`         |
| `downloadFile(String id)`                 | `GET /{id}/download`   | `fileService.downloadFile(id)`    |
| `deleteFile(String id)`                   | `DELETE /{id}`         | `fileService.deleteFileById(id)`  |
| `deleteAllFiles()`                        | `DELETE /`             | `fileService.deleteAllFiles()`    |

### Rules

- Controller methods MUST NOT contain business logic
- All methods return `ResponseEntity<ApiResponse<T>>`
- File streaming (download) returns `Resource` with `Content-Disposition: attachment`
- Rate limiting applied to upload endpoint only (via interceptor or annotation)
- All exceptions propagate to `GlobalExceptionHandler` — no try/catch in controller unless shaping a specific `Resource` response

---

## 2. Service Layer

**File**: `service/FileService.java`

**MERN equivalent**: `services/file.service.js`

**Responsibility**: All business logic. Calls `FileRepository` interface and `FileStorageUtil` for disk operations.

### Method Responsibilities

| Method                             | Logic                                                                         |
|------------------------------------|-------------------------------------------------------------------------------|
| `uploadFiles(MultipartFile[])`     | Save files to disk via `FileStorageUtil` → call `repository.saveFiles()` → return FileRecords (no path) |
| `listFiles()`                      | Call `repository.listFiles()` → return list (no path, newest first)           |
| `downloadFile(String id)`          | Call `repository.getFileById(id)` → return file path for streaming (path is internal only) |
| `deleteFileById(String id)`        | Call `repository.deleteFileById(id)` → get path → `FileStorageUtil.delete(path)` (ignore if missing) |
| `deleteAllFiles()`                 | Call `repository.deleteAllFiles()` → get paths → delete each from disk (ignore missing) |

### Rules

- NEVER imports any database-specific class (no `MongoTemplate`, no `EntityManager`, no JDBC)
- NEVER returns `path` field to the controller (only uses it internally for disk operations)
- Disk delete operations silently ignore missing files (equivalent to MERN's `ENOENT` handling)
- Depends on `FileRepository` interface via constructor injection (`@Autowired`)

---

## 3. Repository Interface

**File**: `repository/FileRepository.java`

**MERN equivalent**: The `FileRepository` object exported from `db/adapters/<type>/index.js`

**Responsibility**: Contract that all database adapters implement.

### Interface Methods

| Method Signature                                | Returns                  | Path Included? |
|-------------------------------------------------|--------------------------|----------------|
| `saveFiles(List<FileUploadData> files)`         | `List<FileRecord>`       | No             |
| `listFiles()`                                   | `List<FileRecord>`       | No             |
| `getFileById(String id)`                        | `FileRecord`             | Yes            |
| `deleteFileById(String id)`                     | `FileRecord`             | Yes            |
| `deleteAllFiles()`                              | `List<FileRecord>`       | Yes            |

`FileUploadData` is an internal DTO carrying the metadata from `MultipartFile` plus the stored disk path.

`FileRecord` is the universal output DTO — same shape regardless of which adapter produced it.

---

## 4. Repository Implementations (Adapters)

Each adapter is activated by its Spring profile. Only one is instantiated at runtime.

### 4a. MongoDB Adapter

**File**: `repository/mongodb/MongoFileRepository.java`
**Profile**: `@Profile("mongodb")`
**Dependency**: Spring Data MongoDB (`MongoTemplate` or `MongoRepository`)

Responsibilities:
- Implements all five `FileRepository` methods
- Uses `FileDocument` (annotated with `@Document`) as the persistence model
- Maps `FileDocument` to `FileRecord` DTO in every return
- Excludes `path` field from `saveFiles()` and `listFiles()` results
- `listFiles()` sorts by `createdAt` descending
- MongoDB auto-creates the database on first write (no explicit creation needed)

### 4b. PostgreSQL Adapter

**File**: `repository/postgresql/PgFileRepository.java`
**Profile**: `@Profile("postgresql")`
**Dependency**: Spring Data JPA with PostgreSQL driver

Responsibilities:
- Implements all five `FileRepository` methods
- Uses `FileEntity` (annotated with `@Entity`, `@Table(name = "files")`) as the persistence model
- Primary key: UUID type with `gen_random_uuid()` default
- Hibernate `ddl-auto=update` creates the `files` table if missing (equivalent to MERN's auto-DDL in `connect()`)
- Maps `FileEntity` to `FileRecord` DTO — snake_case columns (`created_at`) mapped to camelCase fields (`createdAt`) via `@Column` annotations
- Excludes `path` from list/save results

### 4c. SQL Server Adapter

**File**: `repository/sqlserver/MssqlFileRepository.java`
**Profile**: `@Profile("sqlserver")`
**Dependency**: Spring Data JPA with `mssql-jdbc` driver

Responsibilities:
- Implements all five `FileRepository` methods
- Uses the same `FileEntity` as PostgreSQL (shared JPA entity) with SQL Server dialect
- Primary key: UNIQUEIDENTIFIER with `NEWID()` default
- Hibernate `ddl-auto=update` creates the `files` table if missing
- NVARCHAR column types handled by Hibernate's SQL Server dialect automatically
- Maps `FileEntity` to `FileRecord` DTO
- Excludes `path` from list/save results

---

## 5. Model / Entity Layer

### FileEntity.java (SQL databases — PostgreSQL and SQL Server)

**MERN equivalent**: Table schema defined inside each SQL adapter's `connect()` function

| Field          | JPA Annotation                                          | SQL Type (PG)                    | SQL Type (MSSQL)               |
|----------------|---------------------------------------------------------|----------------------------------|--------------------------------|
| `id`           | `@Id @GeneratedValue(strategy = GenerationType.UUID)`   | UUID DEFAULT gen_random_uuid()   | UNIQUEIDENTIFIER DEFAULT NEWID()|
| `originalname` | `@Column(nullable = false, length = 255)`               | VARCHAR(255) NOT NULL            | NVARCHAR(255) NOT NULL         |
| `filename`     | `@Column(nullable = false, unique = true, length = 255)`| VARCHAR(255) NOT NULL UNIQUE     | NVARCHAR(255) NOT NULL UNIQUE  |
| `mimetype`     | `@Column(nullable = false, length = 100)`               | VARCHAR(100) NOT NULL            | NVARCHAR(100) NOT NULL         |
| `size`         | `@Column(nullable = false)`                             | BIGINT NOT NULL                  | BIGINT NOT NULL                |
| `path`         | `@Column(nullable = false, length = 500)`               | VARCHAR(500) NOT NULL            | NVARCHAR(500) NOT NULL         |
| `createdAt`    | `@CreationTimestamp`                                    | TIMESTAMPTZ DEFAULT NOW()        | DATETIME2 DEFAULT GETUTCDATE() |
| `updatedAt`    | `@UpdateTimestamp`                                      | TIMESTAMPTZ DEFAULT NOW()        | DATETIME2 DEFAULT GETUTCDATE() |

### FileDocument.java (MongoDB)

**MERN equivalent**: `models/File.model.js` (Mongoose schema)

| Field          | Spring Data Annotation              | MongoDB Type       |
|----------------|-------------------------------------|--------------------|
| `id`           | `@Id` (auto-generated ObjectId)     | ObjectId           |
| `originalname` | `@Field`                            | String             |
| `filename`     | `@Indexed(unique = true)`           | String             |
| `mimetype`     | `@Field`                            | String             |
| `size`         | `@Field`                            | Long               |
| `path`         | `@Field`                            | String             |
| `createdAt`    | `@CreatedDate`                      | Date               |
| `updatedAt`    | `@LastModifiedDate`                 | Date               |

### FileRecord.java (Universal DTO)

**MERN equivalent**: The `FileRecord` shape returned by every adapter

This is a plain Java class (or Java record) used by all adapters as the return type. It ensures a uniform shape regardless of the underlying database.

| Field          | Java Type  | Notes                                                         |
|----------------|------------|---------------------------------------------------------------|
| `id`           | `String`   | DB identifier cast to String (ObjectId / UUID / int)          |
| `originalname` | `String`   | Original filename from browser (trimmed)                       |
| `filename`     | `String`   | Server-generated unique name                                   |
| `mimetype`     | `String`   | MIME type string                                               |
| `size`         | `Long`     | File size in bytes                                             |
| `createdAt`    | `String`   | ISO 8601 timestamp                                             |
| `updatedAt`    | `String`   | ISO 8601 timestamp                                             |
| `path`         | `String`   | Present ONLY in `getFileById()` and `deleteFileById()` returns |

---

## 6. Exception Handling

**File**: `exception/GlobalExceptionHandler.java`

**MERN equivalent**: `middleware/errorHandler.js`

### Exception Mapping

| Exception / Condition                          | HTTP Status | Response Message                     |
|------------------------------------------------|-------------|--------------------------------------|
| `MaxUploadSizeExceededException`               | 413         | File exceeds maximum allowed size    |
| `MultipartException` (file count exceeded)     | 400         | Too many files (max 10)              |
| `InvalidFileException` (MIME not in whitelist) | 415         | File type not allowed                |
| `InvalidFileException` (no files in request)   | 400         | No files provided                    |
| `InvalidFileException` (bad ID format)         | 400         | Invalid file ID format               |
| `FileNotFoundException`                        | 404         | File not found                       |
| Any other `Exception`                          | 500         | Internal server error                |

### Rules

- All exceptions produce the standard `ApiResponse` envelope: `{ success: false, message: "..." }`
- Stack traces are logged server-side only — never sent to clients
- DB-specific exceptions (Hibernate, Mongo) are caught and wrapped before reaching the handler
- Invalid ID format detection is DB-agnostic (validate UUID format before querying)

---

## 7. Validation

**File**: `validation/FileUploadConstraints.java`

**MERN equivalent**: `validators/file.schema.js`

This class is the **single source of truth** for upload constraints on the backend.

### Constants

| Constant           | Value                | Notes                                          |
|--------------------|----------------------|------------------------------------------------|
| `ALLOWED_MIMES`   | Set of 17 MIME types | Identical to MERN whitelist (see api-contracts.md) |
| `MAX_FILE_SIZE`    | 104,857,600 (100 MB) | Per-file maximum                               |
| `MAX_FILES`        | 10                   | Per-request maximum                            |

These constants feed into:
- `spring.servlet.multipart.max-file-size` and `max-request-size` in `application.yml`
- Custom MIME validation logic in the service or a dedicated validator
- Frontend `file-upload.schema.ts` (must mirror these values exactly)

---

## 8. Configuration

### MultipartConfig.java

**MERN equivalent**: Multer configuration in `middleware/upload.js`

Configures Spring's multipart file handling:
- Max file size: 100 MB (from `FileUploadConstraints.MAX_FILE_SIZE`)
- Max request size: 1 GB (100 MB x 10 files)
- Temp file location for streaming uploads
- Upload directory path (from `application.yml` property `file.upload-dir`)

### CorsConfig.java

**MERN equivalent**: `cors({ origin: process.env.CLIENT_URL })`

Restricts cross-origin requests to the `CLIENT_URL` property only. Implemented via `WebMvcConfigurer.addCorsMappings()`.

### RateLimitConfig.java

**MERN equivalent**: `middleware/rateLimiter.js`

Rate limiting on the upload endpoint only: 20 requests per 15 minutes per IP. Implemented via Bucket4j filter or a custom `HandlerInterceptor` registered on the `/api/files/upload` path.

---

## 9. Utility

### FileStorageUtil.java

**MERN equivalent**: Multer disk storage + `fs.unlinkSync` in service

Responsibilities:
- Save `MultipartFile` to disk with a unique filename (`timestamp-random.ext`)
- Create the upload directory on application startup if it does not exist
- Delete a file from disk by path (silently ignore if missing)
- Resolve file path for streaming/download
- Upload directory path is configurable via `file.upload-dir` property

---

## 10. Responsibility Boundaries

| Concern                        | Controller | Service | Repository | Adapter |
|--------------------------------|------------|---------|------------|---------|
| HTTP request/response shaping  | ✅          | ❌       | ❌          | ❌       |
| Business logic                 | ❌          | ✅       | ❌          | ❌       |
| Disk file operations           | ❌          | ✅       | ❌          | ❌       |
| Calling repository interface   | ❌          | ✅       | —          | —       |
| DB connection lifecycle        | ❌          | ❌       | ❌          | ✅       |
| SQL / query / ODM logic        | ❌          | ❌       | ❌          | ✅       |
| Returning FileRecord shape     | ❌          | ❌       | ❌          | ✅       |
| Excluding `path` from outputs  | ❌          | ❌       | ❌          | ✅       |
| Auto-create DB/table if missing| ❌          | ❌       | ❌          | ✅       |
