# Architecture — File Upload Module (Spring Boot)

> Overall system design for the File Upload module, mapped from the original
> MERN architecture to Java Spring Boot with a database-agnostic adapter layer.

---

## System Overview

A **production-ready, full-stack File Upload module** with a database-agnostic
backend (MongoDB / PostgreSQL / SQL Server — selected via `application.yml`
profile at runtime). It provides drag-and-drop file management with a
dark-themed table UI (NAME / TYPE / SIZE / ACTIONS), per-file download and
delete, bulk remove-all, animated row transitions, and upload progress tracking.

The database layer is **fully abstracted** via a repository adapter pattern.
Switching databases requires only changing the active Spring profile — zero
code changes.

---

## Architecture Principles

1. **Clean Architecture** — strict layered boundaries enforced by package structure
2. **Dependency Inversion** — service layer depends on repository interfaces, never on concrete DB implementations
3. **Single Responsibility** — each class/component has exactly one reason to change
4. **Configuration over Code** — database selection, file limits, CORS origins — all externalised to configuration
5. **Adapter Pattern** — each database has its own repository implementation behind a common interface
6. **Shared Validation** — validation constants (MIME whitelist, size limits) defined once, consumed by both backend and frontend

---

## Layer Map — MERN to Spring Boot

| MERN Layer                        | Spring Boot Equivalent                          | Package / Location                              |
|-----------------------------------|--------------------------------------------------|--------------------------------------------------|
| `routes/file.routes.js`          | Controller request mapping annotations           | `controller/FileController.java`                |
| `controllers/file.controller.js` | `@RestController` methods                        | `controller/FileController.java`                |
| `services/file.service.js`       | `@Service` class                                 | `service/FileService.java`                      |
| `db/index.js` (dispatcher)       | Spring profile-based bean selection              | `config/DatabaseConfig.java`                    |
| `db/adapters/mongodb/index.js`   | `@Profile("mongodb")` repository implementation  | `repository/mongodb/MongoFileRepository.java`   |
| `db/adapters/postgresql/index.js`| `@Profile("postgresql")` repository implementation| `repository/postgresql/PgFileRepository.java`  |
| `db/adapters/sqlserver/index.js` | `@Profile("sqlserver")` repository implementation| `repository/sqlserver/MssqlFileRepository.java` |
| `models/File.model.js`           | JPA `@Entity` / MongoDB `@Document` classes      | `model/FileEntity.java`                         |
| `middleware/upload.js`            | `MultipartFile` config + validation interceptor  | `config/MultipartConfig.java`                   |
| `middleware/errorHandler.js`      | `@ControllerAdvice` global exception handler     | `exception/GlobalExceptionHandler.java`         |
| `middleware/rateLimiter.js`       | Bucket4j / custom interceptor                    | `config/RateLimitConfig.java`                   |
| `validators/file.schema.js`      | Validation constants class                       | `validation/FileUploadConstraints.java`         |
| `config/db.js`                   | Spring auto-configuration + profiles             | `application.yml` + profile-specific YAML       |

---

## High-Level Architecture Diagram

```
                        ┌──────────────────────────────────────┐
                        │           React Frontend             │
                        │  (TypeScript + Vite + Tailwind v4)   │
                        └──────────────┬───────────────────────┘
                                       │  HTTP (Axios)
                                       │  baseURL: /api
                                       ▼
                        ┌──────────────────────────────────────┐
                        │         Spring Boot Backend          │
                        │                                      │
                        │  ┌────────────────────────────────┐  │
                        │  │     Controller Layer            │  │
                        │  │  FileController (@RestController)│  │
                        │  └──────────────┬─────────────────┘  │
                        │                 │                     │
                        │  ┌──────────────▼─────────────────┐  │
                        │  │     Service Layer               │  │
                        │  │  FileService (@Service)         │  │
                        │  │  - Business logic               │  │
                        │  │  - Disk file operations          │  │
                        │  │  - Calls repository interface    │  │
                        │  └──────────────┬─────────────────┘  │
                        │                 │                     │
                        │  ┌──────────────▼─────────────────┐  │
                        │  │   Repository Interface          │  │
                        │  │   FileRepository (interface)    │  │
                        │  └──┬───────────┬────────────┬────┘  │
                        │     │           │            │        │
                        │  ┌──▼──┐  ┌─────▼────┐  ┌───▼────┐  │
                        │  │Mongo│  │PostgreSQL │  │SQL Srv │  │
                        │  │Impl │  │  Impl     │  │ Impl   │  │
                        │  └──┬──┘  └─────┬────┘  └───┬────┘  │
                        │     │           │            │        │
                        └─────┼───────────┼────────────┼───────┘
                              │           │            │
                              ▼           ▼            ▼
                          MongoDB    PostgreSQL    SQL Server
```

---

## Package Structure

```
src/main/java/com/module/fileupload/
├── FileUploadApplication.java          ← Spring Boot entry point
├── config/
│   ├── MultipartConfig.java            ← File upload limits (size, count)
│   ├── CorsConfig.java                 ← CORS restricted to CLIENT_URL
│   ├── RateLimitConfig.java            ← Rate limiting configuration
│   └── DatabaseConfig.java             ← Profile-based datasource setup
├── controller/
│   └── FileController.java             ← REST endpoints (@RestController)
├── service/
│   └── FileService.java                ← Business logic (@Service)
├── repository/
│   ├── FileRepository.java             ← Interface (adapter contract)
│   ├── mongodb/
│   │   └── MongoFileRepository.java    ← @Profile("mongodb") implementation
│   ├── postgresql/
│   │   └── PgFileRepository.java       ← @Profile("postgresql") implementation
│   └── sqlserver/
│       └── MssqlFileRepository.java    ← @Profile("sqlserver") implementation
├── model/
│   ├── FileEntity.java                 ← JPA entity (SQL databases)
│   ├── FileDocument.java               ← MongoDB document
│   └── FileRecord.java                 ← Universal DTO (returned by all adapters)
├── dto/
│   ├── ApiResponse.java                ← Standard { success, data | message } envelope
│   └── FileUploadResponse.java         ← Upload-specific response wrapper
├── exception/
│   ├── GlobalExceptionHandler.java     ← @ControllerAdvice
│   ├── FileNotFoundException.java      ← 404 custom exception
│   └── InvalidFileException.java       ← 400/413/415 custom exception
├── validation/
│   └── FileUploadConstraints.java      ← MIME whitelist, size/count constants
└── util/
    └── FileStorageUtil.java            ← Disk operations (save, delete, stream)

src/main/resources/
├── application.yml                     ← Common config (port, upload dir, CORS)
├── application-mongodb.yml             ← MongoDB connection (spring.data.mongodb.uri)
├── application-postgresql.yml          ← PostgreSQL connection (spring.datasource.*)
└── application-sqlserver.yml           ← SQL Server connection (spring.datasource.*)
```

---

## Configuration Profiles

Database selection uses Spring's `spring.profiles.active` property. Each
profile activates the corresponding repository implementation via `@Profile`.

```
# Switch to MongoDB:
spring.profiles.active=mongodb

# Switch to PostgreSQL:
spring.profiles.active=postgresql

# Switch to SQL Server:
spring.profiles.active=sqlserver
```

Only ONE profile is active at a time. The active profile determines:

- Which `application-{profile}.yml` is loaded
- Which `@Profile`-annotated repository bean is instantiated
- Which database driver and connection pool are configured

---

## Cross-Cutting Concerns

| Concern               | MERN Approach                     | Spring Boot Approach                          |
|-----------------------|-----------------------------------|-----------------------------------------------|
| Error handling        | `errorHandler.js` middleware      | `@ControllerAdvice` + custom exceptions       |
| Rate limiting         | `express-rate-limit` middleware   | Bucket4j interceptor or filter                |
| CORS                  | `cors()` with `CLIENT_URL`       | `@CrossOrigin` or `WebMvcConfigurer`          |
| File upload limits    | Multer `limits` config            | `spring.servlet.multipart.*` properties       |
| MIME validation       | Multer `fileFilter` + Zod         | Custom validator + `FileUploadConstraints`    |
| Env configuration     | `dotenv` + `.env` files           | `application.yml` + profile YAML files        |
| DB auto-creation      | Adapter `connect()` logic         | Hibernate `ddl-auto` / Flyway / adapter logic |
| Health check          | `GET /health`                     | Spring Boot Actuator `/actuator/health`       |

---

## Technology Stack

| Layer         | Technology                                                                    |
|---------------|-------------------------------------------------------------------------------|
| Backend       | Java 17+ / Spring Boot 3.x, clean architecture                               |
| ORM           | Hibernate (JPA) for SQL databases                                             |
| MongoDB       | Spring Data MongoDB                                                           |
| SQL Server    | Spring Data JPA with `mssql-jdbc` driver                                      |
| PostgreSQL    | Spring Data JPA with `postgresql` driver                                      |
| DB selection  | `spring.profiles.active` → `@Profile` beans → correct adapter at runtime     |
| Storage       | `MultipartFile` → disk storage in configurable `upload-dir`                   |
| Validation    | `FileUploadConstraints.java` — single source of truth for MIME/size/count     |
| Security      | Rate limiting (Bucket4j), CORS config, path never exposed in responses        |
| Frontend      | React 18 + Vite 6 + TypeScript (strict mode, no `any`)                       |
| Styling       | Tailwind CSS v4 (`@tailwindcss/vite` plugin)                                 |
| UI primitives | shadcn/ui + Ark UI file upload                                                |
| Icons         | lucide-react                                                                  |
| HTTP client   | Axios (baseURL: `/api`, 2 min timeout)                                        |
| Animation     | motion v12 (`motion/react`)                                                   |
| Routing       | react-router v7 (BrowserRouter)                                               |

---

## Module Status

| Module      | Status     | Output Path                    |
|-------------|------------|--------------------------------|
| File Upload | 🔲 Design  | `SPRINGBOOT/`                  |
| Auth/Login  | 🔲 Planned | —                              |
| RBAC        | 🔲 Planned | —                              |
| Billing     | 🔲 Planned | —                              |
