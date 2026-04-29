# Data Flow — Upload Lifecycle (Frontend → Backend → Database)

> End-to-end data flow for every operation in the File Upload module.
> Covers the complete request lifecycle from user interaction in React
> through the Spring Boot backend to the selected database adapter.

---

## System Overview Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                        React Frontend                           │
│  FileUploadPage → useFiles hook → fileService (Axios)          │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           │  HTTP  (baseURL: /api)
                           │  Vite proxy → http://localhost:8080
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Spring Boot Backend                           │
│                                                                 │
│  FileController (@RestController, /api/files)                   │
│       │                                                         │
│       ▼                                                         │
│  FileService (@Service)                                         │
│       │                  │                                      │
│       ▼                  ▼                                      │
│  FileRepository     FileStorageUtil                             │
│  (interface)        (disk operations)                           │
│       │                                                         │
│  ┌────┼────────────────┐                                        │
│  │    │    @Profile     │                                        │
│  │ ┌──▼──────────────┐ │                                        │
│  │ │ MongoFileRepo   │ │ ← @Profile("mongodb")                  │
│  │ ├─────────────────┤ │                                        │
│  │ │ PgFileRepo      │ │ ← @Profile("postgresql")               │
│  │ ├─────────────────┤ │                                        │
│  │ │ MssqlFileRepo   │ │ ← @Profile("sqlserver")                │
│  │ └─────────────────┘ │                                        │
│  └─────────┬───────────┘                                        │
└────────────┼────────────────────────────────────────────────────┘
             │
             ▼
     ┌───────────────┐
     │   Database     │
     │  (one active)  │
     │  MongoDB /     │
     │  PostgreSQL /  │
     │  SQL Server    │
     └───────────────┘
```

---

## Application Startup Flow

```
Spring Boot Application starts
    │
    ▼
Reads application.yml
    │ spring.profiles.active = <mongodb | postgresql | sqlserver>
    ▼
Loads profile-specific YAML
    │ application-{profile}.yml → connection properties
    ▼
Spring IoC container initializes beans
    │
    ├── Instantiates @Profile-matching FileRepository implementation
    │     ├── mongodb    → MongoFileRepository bean created
    │     ├── postgresql → PgFileRepository bean created
    │     └── sqlserver  → MssqlFileRepository bean created
    │
    ├── Establishes database connection
    │     ├── mongodb    → MongoClient connects to MongoDB URI
    │     ├── postgresql → HikariCP pool connects to PostgreSQL
    │     └── sqlserver  → HikariCP pool connects to SQL Server
    │
    ├── Auto-creates schema if missing
    │     ├── mongodb    → Collection created on first write (implicit)
    │     ├── postgresql → Hibernate ddl-auto=update creates `files` table
    │     └── sqlserver  → Hibernate ddl-auto=update creates `files` table
    │
    ├── FileService bean created (injected with FileRepository interface)
    ├── FileController bean created (injected with FileService)
    ├── FileStorageUtil initializes upload directory (creates if missing)
    └── Server ready on port 8080
```

---

## Flow 1: Upload Files

### User Action
User clicks "Add files" or drags files onto the dropzone.

### Frontend Flow

```
User picks files
    │
    ▼
Ark UI FileUpload.Root fires onFileAccept({ acceptedFiles })
    │
    ▼
handleUpload(acceptedFiles) in FileUploadPage
    │
    ├── Calls useFiles.uploadFiles(acceptedFiles)
    │     │
    │     ├── setLoading(true)
    │     ├── setUploadProgress(0)
    │     │
    │     ├── fileService.uploadFiles(files, setUploadProgress)
    │     │     │
    │     │     │  Constructs FormData with field name "files"
    │     │     │  POST /api/files/upload
    │     │     │  Content-Type: multipart/form-data
    │     │     │  Axios onUploadProgress → setUploadProgress(0–100)
    │     │     │
    │     │     ▼
    │     │   [Backend processes — see below]
    │     │     │
    │     │     ▼
    │     │   Response: { success: true, data: [...FileRecords] }
    │     │
    │     ├── setUploadProgress(null)  ← hide progress bar
    │     └── refresh()  → GET /api/files → setFiles(data)
    │
    └── setUploadKey(k + 1)  ← reset Ark UI Root for next upload
```

### Backend Flow

```
POST /api/files/upload arrives
    │
    ▼
Rate Limit Check (Bucket4j / interceptor)
    │ 20 req / 15 min per IP
    │ If exceeded → 429 Too Many Requests
    ▼
Spring MultipartResolver parses request
    │ Extracts MultipartFile[] from "files" field
    │ If file size > 100 MB → MaxUploadSizeExceededException → 413
    ▼
FileController.uploadFiles(MultipartFile[] files)
    │
    │ Validates: files not empty (else → 400)
    │ Validates: files.length <= 10 (else → 400)
    ▼
FileService.uploadFiles(files)
    │
    ├── For each MultipartFile:
    │     ├── Validate MIME type against FileUploadConstraints.ALLOWED_MIMES
    │     │   (if not in whitelist → 415 InvalidFileException)
    │     ├── Generate unique filename: timestamp-random.extension
    │     └── FileStorageUtil.save(file, uniqueName) → saves to upload-dir
    │
    ├── Build List<FileUploadData> with metadata + disk paths
    │
    ├── repository.saveFiles(fileUploadDataList)
    │     │
    │     ▼
    │   [Adapter inserts records into active database]
    │     ├── mongodb    → MongoTemplate.insertAll(documents)
    │     ├── postgresql → JpaRepository.saveAll(entities)
    │     └── sqlserver  → JpaRepository.saveAll(entities)
    │     │
    │     ▼
    │   Returns List<FileRecord> (WITHOUT path)
    │
    └── Returns FileRecords to controller
    │
    ▼
FileController returns ResponseEntity<ApiResponse>
    │ Status: 201 Created
    │ Body: { success: true, data: [...FileRecords] }
    ▼
Response sent to frontend
```

---

## Flow 2: List Files

### Frontend Flow

```
Page loads (or refresh triggered)
    │
    ▼
useFiles.refresh()
    │
    ├── fileService.listFiles()
    │     │  GET /api/files
    │     ▼
    │   [Backend processes]
    │     │
    │     ▼
    │   Response: { success: true, data: [...FileRecords] }
    │
    └── setFiles(data) → table re-renders with AnimatePresence
```

### Backend Flow

```
GET /api/files arrives
    │
    ▼
FileController.listFiles()
    │
    ▼
FileService.listFiles()
    │
    ▼
repository.listFiles()
    │
    ▼
[Adapter queries active database]
    ├── mongodb    → find all, sort createdAt DESC, exclude path
    ├── postgresql → SELECT (no path), ORDER BY created_at DESC
    └── sqlserver  → SELECT (no path), ORDER BY created_at DESC
    │
    ▼
Returns List<FileRecord> (WITHOUT path, newest first)
    │
    ▼
FileController returns ResponseEntity<ApiResponse>
    Status: 200 OK
    Body: { success: true, data: [...FileRecords] }
```

---

## Flow 3: Download File

### Frontend Flow

```
User clicks download icon on a row
    │
    ▼
useFiles.downloadFile(id)
    │
    ├── fileService.downloadFile(id)
    │     │  GET /api/files/{id}/download
    │     │  responseType: 'blob'
    │     ▼
    │   [Backend streams file]
    │     │
    │     ▼
    │   Binary blob response
    │
    ├── Create object URL: URL.createObjectURL(blob)
    ├── Create <a> element with download attribute
    ├── Programmatic click → browser saves file
    └── URL.revokeObjectURL(url)
```

### Backend Flow

```
GET /api/files/{id}/download arrives
    │
    ▼
FileController.downloadFile(String id)
    │
    │ Validate ID format (else → 400)
    ▼
FileService.downloadFile(id)
    │
    ▼
repository.getFileById(id)
    │
    ▼
[Adapter queries active database — returns FileRecord WITH path]
    ├── mongodb    → findById(ObjectId) → include path
    ├── postgresql → SELECT * WHERE id = UUID → include path
    └── sqlserver  → SELECT * WHERE id = UUID → include path
    │
    │ If not found → FileNotFoundException → 404
    ▼
Returns FileRecord with path to service
    │
    ▼
Service returns path + originalname to controller
    │
    ▼
FileController streams file
    │ Content-Type: file's mimetype
    │ Content-Disposition: attachment; filename="originalname"
    │ Body: binary file stream from disk
    │
    │ NOTE: path is NEVER sent in the response body or headers
    ▼
Binary stream sent to frontend
```

---

## Flow 4: Delete Single File

### Frontend Flow

```
User clicks delete icon on a row
    │
    ▼
useFiles.deleteFile(id)
    │
    ├── fileService.deleteFile(id)
    │     │  DELETE /api/files/{id}
    │     ▼
    │   [Backend processes]
    │     │
    │     ▼
    │   Response: { success: true, message: "File deleted" }
    │
    └── refresh() → GET /api/files → row fades out via AnimatePresence
```

### Backend Flow

```
DELETE /api/files/{id} arrives
    │
    ▼
FileController.deleteFile(String id)
    │
    │ Validate ID format (else → 400)
    ▼
FileService.deleteFileById(id)
    │
    ▼
repository.deleteFileById(id)
    │
    ▼
[Adapter queries + deletes from active database]
    ├── mongodb    → find by ObjectId (with path) → deleteOne
    ├── postgresql → find by UUID (with path) → delete entity
    └── sqlserver  → find by UUID (with path) → delete entity
    │
    │ If not found → FileNotFoundException → 404
    ▼
Returns FileRecord WITH path
    │
    ▼
FileStorageUtil.delete(record.path)
    │ Removes file from disk
    │ Silently ignores if file is already missing
    ▼
FileController returns ResponseEntity<ApiResponse>
    Status: 200 OK
    Body: { success: true, message: "File deleted" }
```

---

## Flow 5: Delete All Files

### Frontend Flow

```
User clicks "Remove all" button
    │
    ▼
useFiles.deleteAllFiles()
    │
    ├── fileService.deleteAllFiles()
    │     │  DELETE /api/files
    │     ▼
    │   [Backend processes]
    │     │
    │     ▼
    │   Response: { success: true, message: "All files deleted" }
    │
    └── refresh() → GET /api/files → returns [] → dropzone shown
```

### Backend Flow

```
DELETE /api/files arrives
    │
    ▼
FileController.deleteAllFiles()
    │
    ▼
FileService.deleteAllFiles()
    │
    ▼
repository.deleteAllFiles()
    │
    ▼
[Adapter queries + deletes all from active database]
    ├── mongodb    → find all (with paths) → deleteMany
    ├── postgresql → find all (with paths) → deleteAll
    └── sqlserver  → find all (with paths) → deleteAll
    │
    ▼
Returns List<FileRecord> WITH paths
    │
    ▼
For each record:
    FileStorageUtil.delete(record.path)
    │ Silently ignores missing files
    ▼
FileController returns ResponseEntity<ApiResponse>
    Status: 200 OK
    Body: { success: true, message: "All files deleted" }
```

---

## Error Flow

```
Exception occurs at any layer
    │
    ▼
Exception propagates up to controller
    │
    ▼
GlobalExceptionHandler (@ControllerAdvice) catches it
    │
    ├── MaxUploadSizeExceededException → 413
    ├── InvalidFileException (no files)    → 400
    ├── InvalidFileException (too many)    → 400
    ├── InvalidFileException (bad MIME)    → 415
    ├── InvalidFileException (bad ID)      → 400
    ├── FileNotFoundException              → 404
    ├── RateLimitExceededException         → 429
    └── Exception (catch-all)              → 500
    │
    ▼
Returns: { success: false, message: "Human-readable error" }
    │
    │ Stack trace logged server-side ONLY
    │ DB-specific details NEVER exposed
    ▼
Frontend Axios error
    │
    ▼
useFiles catch block
    │
    ├── setError(error.response.data.message || error.message)
    └── FileUploadPage renders inline red banner
```

---

## Database Adapter Dispatch (Runtime)

```
spring.profiles.active = postgresql  (example)
    │
    ▼
Spring IoC scans @Profile annotations
    │
    ├── MongoFileRepository  @Profile("mongodb")    → SKIPPED (profile mismatch)
    ├── PgFileRepository     @Profile("postgresql") → INSTANTIATED ✅
    └── MssqlFileRepository  @Profile("sqlserver")  → SKIPPED (profile mismatch)
    │
    ▼
FileService constructor receives FileRepository
    │ (injected as PgFileRepository — but service sees only the interface)
    ▼
All repository method calls go through PgFileRepository
    │
    ▼
PgFileRepository uses Spring Data JPA + PostgreSQL driver
    │
    ▼
Queries hit PostgreSQL database
```

---

## File Lifecycle Summary

```
                 ┌──────────┐
                 │  Browser  │
                 └────┬─────┘
                      │ User selects files
                      ▼
              ┌───────────────┐
              │ FormData POST │
              │ multipart     │
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Rate Limiter  │──→ 429 if exceeded
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ MIME + Size   │──→ 413 / 415 if invalid
              │ Validation    │
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Save to Disk  │
              │ (upload-dir)  │
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Save Metadata │
              │ to Database   │
              │ (via adapter) │
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Return        │
              │ FileRecord    │  ← path excluded
              │ (201 Created) │
              └───────────────┘

         ... file lives on disk + metadata in DB ...

              ┌───────────────┐
              │ DELETE request │
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Fetch record  │
              │ WITH path     │  ← adapter returns path for internal use
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Delete from   │
              │ Database      │
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Delete from   │
              │ Disk          │  ← silently ignore if missing
              └───────┬───────┘
                      │
                      ▼
              ┌───────────────┐
              │ Return 200 OK │
              │ "File deleted"│
              └───────────────┘
```

---

## Key Invariants (All Flows)

1. **`path` never leaves the backend** — excluded from all API responses; used only for disk operations
2. **FileRecord shape is universal** — every adapter returns the exact same DTO structure
3. **Database is transparent** — switching profiles changes nothing in the data flow; only the adapter implementation differs
4. **Disk operations are in the service** — adapters handle only DB persistence; service handles file I/O
5. **Errors are caught centrally** — `GlobalExceptionHandler` maps all exceptions to the standard `{ success, message }` envelope
6. **Frontend is fully agnostic** — it communicates only through the REST API; no knowledge of backend technology or database
