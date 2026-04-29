# API Contracts — Endpoints, Payloads, and Responses

> Complete REST API specification for the File Upload module.
> The contract is **identical regardless of which database adapter is active**
> and is preserved 1:1 from the MERN source architecture.

---

## Base Path

All endpoints are mounted at `/api/files`.

The contract is the same whether the backend is MERN (Express) or Spring Boot — only
the internal implementation differs. The frontend and any API consumers see the
exact same request/response shapes.

---

## Standard Response Envelope

Every endpoint returns one of two shapes:

**Success:**
```
{
  "success": true,
  "data": <payload>
}
```

**Error:**
```
{
  "success": false,
  "message": "<error string>"
}
```

Spring Boot implements this via an `ApiResponse<T>` generic DTO class.

---

## Endpoint Summary

| Method | Endpoint              | Auth | Rate Limited | Description              |
|--------|-----------------------|------|--------------|--------------------------|
| POST   | `/api/files/upload`   | —    | 20 req/15min | Upload 1–10 files        |
| GET    | `/api/files`          | —    | —            | List all (newest first)  |
| GET    | `/api/files/{id}/download` | — | —           | Stream file to browser   |
| DELETE | `/api/files`          | —    | —            | Delete all files         |
| DELETE | `/api/files/{id}`     | —    | —            | Delete single file       |

---

## POST `/api/files/upload`

Upload one or more files.

### Request

| Field           | Value                                           |
|-----------------|-------------------------------------------------|
| Method          | POST                                            |
| Content-Type    | `multipart/form-data`                           |
| Field name      | `files`                                         |
| Max files       | 10 per request                                  |
| Max file size   | 100 MB per file                                 |
| Allowed MIME    | 17 types (see whitelist below)                  |

### Success Response — `201 Created`

```
{
  "success": true,
  "data": [
    {
      "id": "string",
      "originalname": "string",
      "filename": "string",
      "mimetype": "string",
      "size": 1024,
      "createdAt": "2026-04-29T10:00:00.000Z",
      "updatedAt": "2026-04-29T10:00:00.000Z"
    }
  ]
}
```

Note: `path` is **never** included in the response.

### Error Responses

| HTTP Status | Condition                    | Message                               |
|-------------|------------------------------|---------------------------------------|
| 400         | No files in request          | No files provided                     |
| 400         | More than 10 files           | Too many files (maximum 10)           |
| 413         | File exceeds 100 MB          | File exceeds maximum allowed size     |
| 415         | MIME type not in whitelist   | File type not allowed                 |
| 500         | Disk or DB error             | Internal server error                 |

### MERN-to-Spring-Boot Mapping

| MERN Error Source            | Spring Boot Equivalent                          |
|------------------------------|--------------------------------------------------|
| `MulterError` LIMIT_FILE_COUNT | `MultipartException` or pre-validation check    |
| `MulterError` LIMIT_FILE_SIZE  | `MaxUploadSizeExceededException`                |
| `MulterError` LIMIT_UNEXPECTED_FILE | `InvalidFileException` (custom)           |
| No files in request          | `InvalidFileException` (custom)                  |

---

## GET `/api/files`

List all uploaded files, newest first.

### Request

No parameters. No request body.

### Success Response — `200 OK`

```
{
  "success": true,
  "data": [
    {
      "id": "string",
      "originalname": "document.pdf",
      "filename": "1714380000000-abc123.pdf",
      "mimetype": "application/pdf",
      "size": 204800,
      "createdAt": "2026-04-29T10:00:00.000Z",
      "updatedAt": "2026-04-29T10:00:00.000Z"
    }
  ]
}
```

Note: `path` is **never** included. Results are sorted by `createdAt` descending.

### Empty State

Returns an empty array when no files exist:
```
{
  "success": true,
  "data": []
}
```

---

## GET `/api/files/{id}/download`

Stream a single file as a binary download.

### Request

| Parameter | Location | Type   | Required | Description            |
|-----------|----------|--------|----------|------------------------|
| `id`      | path     | String | Yes      | File record identifier |

### Success Response — `200 OK`

| Header              | Value                                              |
|---------------------|----------------------------------------------------|
| Content-Type        | The file's original MIME type                      |
| Content-Disposition | `attachment; filename="<originalname>"`             |
| Content-Length      | File size in bytes                                  |

Body: Binary file stream.

The adapter fetches `path` internally to locate the file on disk.
The `path` value is **never** sent to the client.

### Error Responses

| HTTP Status | Condition                            | Message                     |
|-------------|--------------------------------------|-----------------------------|
| 400         | Invalid ID format                    | Invalid file ID format      |
| 404         | File not found in DB or on disk      | File not found              |

---

## DELETE `/api/files/{id}`

Delete a single file (DB record + disk file).

### Request

| Parameter | Location | Type   | Required | Description            |
|-----------|----------|--------|----------|------------------------|
| `id`      | path     | String | Yes      | File record identifier |

### Success Response — `200 OK`

```
{
  "success": true,
  "message": "File deleted"
}
```

### Processing

1. Service calls `repository.deleteFileById(id)` — adapter returns the record with `path`
2. Service calls `FileStorageUtil.delete(path)` to remove the disk file
3. Disk delete silently ignores missing files (file may have been manually removed)

### Error Responses

| HTTP Status | Condition                            | Message                     |
|-------------|--------------------------------------|-----------------------------|
| 400         | Invalid ID format                    | Invalid file ID format      |
| 404         | File not found in DB                 | File not found              |

---

## DELETE `/api/files`

Delete all files (all DB records + all disk files).

### Request

No parameters. No request body.

### Success Response — `200 OK`

```
{
  "success": true,
  "message": "All files deleted"
}
```

### Processing

1. Service calls `repository.deleteAllFiles()` — adapter returns all records with `path`
2. Service iterates and calls `FileStorageUtil.delete(path)` for each file
3. Disk deletes silently ignore missing files

### Empty State

If no files exist, the endpoint still returns 200 with the success message.

---

## FileRecord Shape (Universal — All Adapters)

Every adapter returns this exact shape. This is the DTO that appears in all
API responses (in the `data` field).

| Field          | Type     | Description                                                    |
|----------------|----------|----------------------------------------------------------------|
| `id`           | String   | DB identifier cast to string (ObjectId / UUID / int)           |
| `originalname` | String   | Original filename from browser (trimmed)                        |
| `filename`     | String   | Server-generated unique filename                                |
| `mimetype`     | String   | MIME type string                                                |
| `size`         | Number   | File size in bytes                                              |
| `createdAt`    | String   | ISO 8601 timestamp                                              |
| `updatedAt`    | String   | ISO 8601 timestamp                                              |

**`path` is NEVER included in API responses.** It exists only internally in
`getFileById()` and `deleteFileById()` returns for disk operations.

---

## MIME Whitelist (17 Types)

The following MIME types are accepted. Any other type returns `415`.

| Category      | MIME Types                                                                |
|---------------|---------------------------------------------------------------------------|
| Images        | `image/jpeg`, `image/png`, `image/gif`, `image/webp`                     |
| Documents     | `application/pdf`, `application/msword`, `application/vnd.openxmlformats-officedocument.wordprocessingml.document` |
| Spreadsheets  | `application/vnd.ms-excel`, `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` |
| Archives      | `application/zip`, `application/x-zip-compressed`                        |
| Audio         | `audio/mpeg`, `audio/wav`                                                |
| Video         | `video/mp4`, `video/quicktime`                                           |
| Text          | `text/plain`, `text/csv`                                                 |

---

## Upload Constraints Summary

| Constraint       | Value                          | Enforced By                                      |
|------------------|--------------------------------|--------------------------------------------------|
| Max files        | 10 per request                 | Spring multipart config + controller validation  |
| Max file size    | 100 MB per file                | `spring.servlet.multipart.max-file-size`         |
| MIME whitelist   | 17 types                       | Custom validator (double enforcement with frontend Zod) |
| Rate limit       | 20 requests / 15 min per IP   | Bucket4j or custom interceptor on POST /upload   |

---

## Error Response Format

All errors follow the standard envelope:

```
{
  "success": false,
  "message": "Human-readable error description"
}
```

### Error Categories

| Category                 | HTTP Status | Examples                                    |
|--------------------------|-------------|---------------------------------------------|
| Validation errors        | 400         | No files, too many files, bad ID format     |
| Size exceeded            | 413         | File larger than 100 MB                     |
| Type not allowed         | 415         | MIME not in whitelist                        |
| Not found                | 404         | File ID doesn't exist, file missing on disk |
| Rate limit exceeded      | 429         | Too many upload requests                    |
| Server errors            | 500         | DB failure, disk I/O error                  |

### Rules

- Stack traces are NEVER sent to clients — logged server-side only
- DB-specific error details are NEVER exposed — wrapped in generic messages
- Invalid ID format is detected before querying the database (DB-agnostic validation)
