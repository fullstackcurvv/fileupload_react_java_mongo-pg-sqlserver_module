# Frontend — React Flow and API Interaction

> Documents the React frontend architecture, component hierarchy, state management,
> and API interaction patterns. The frontend is **fully backend-agnostic** — it
> communicates only through the REST API and requires zero changes when switching
> between Spring Boot and MERN backends or between database adapters.

---

## Technology Stack

| Concern     | Technology                                               |
|-------------|----------------------------------------------------------|
| Framework   | React 18 + Vite 6 + TypeScript (strict mode, no `any`)  |
| Styling     | Tailwind CSS v4 (`@tailwindcss/vite` plugin — no config file) |
| UI          | shadcn/ui (primitives at `src/app/components/ui/`)       |
| File UX     | `@ark-ui/react/file-upload` (Root, Trigger, Dropzone)    |
| Icons       | `lucide-react` 0.487                                     |
| HTTP        | Axios (baseURL: `/api`, 2 min timeout)                   |
| Animation   | `motion` v12 (import from `motion/react`, NOT `framer-motion`) |
| Routing     | `react-router` v7 (BrowserRouter)                        |
| Validation  | Zod 3 (`file-upload.schema.ts`)                          |

---

## Directory Structure

```
frontend/
├── vite.config.ts                     ← proxy /api → backend, @ alias → ./src
├── package.json
└── src/
    ├── main.tsx                       ← ReactDOM root
    ├── app/
    │   ├── App.tsx                    ← BrowserRouter + /files route + * redirect
    │   └── components/
    │       └── ui/                    ← shadcn primitives (DO NOT modify)
    ├── components/
    │   └── file-upload/
    │       ├── FileTypeIcon.tsx       ← MIME/ext → lucide icon mapper
    │       ├── FileDropzone.tsx       ← Ark UI Dropzone (empty state)
    │       ├── FileTableRow.tsx       ← Single row with motion animation
    │       └── FileTable.tsx          ← Table header + rows + dropzone switch
    ├── pages/
    │   └── FileUploadPage.tsx         ← Main page (upload, progress, error banner)
    ├── services/
    │   └── fileService.ts             ← Axios API client
    ├── hooks/
    │   └── useFiles.ts                ← State management hook
    ├── validators/
    │   └── file-upload.schema.ts      ← Zod schema (mirrors backend constraints)
    └── styles/
        ├── index.css
        ├── fonts.css
        ├── tailwind.css
        └── theme.css
```

---

## Component Hierarchy

```
App.tsx (BrowserRouter)
  └── Route path="/files"
        └── FileUploadPage.tsx
              │
              ├── FileUpload.Root (Ark UI)
              │     key={uploadKey}              ← reset after each upload
              │     onFileAccept → handleUpload
              │     ├── FileUpload.Trigger       ← "Add files" button
              │     └── FileUpload.Dropzone      ← drag-and-drop zone (via FileDropzone)
              │
              ├── Progress Bar                   ← motion.div width animation (0–100%)
              │
              ├── Error Banner                   ← inline red banner (not toast)
              │
              └── FileTable.tsx
                    ├── Table Header (NAME | TYPE | SIZE | ACTIONS)
                    ├── AnimatePresence
                    │     └── FileTableRow.tsx × N
                    │           ├── FileTypeIcon.tsx (MIME → icon)
                    │           ├── File name, type label, formatted size
                    │           ├── Download icon → downloadFile(id)
                    │           └── Delete icon → deleteFileById(id)
                    │
                    └── FileDropzone.tsx (shown when files array is empty)
```

---

## State Management — useFiles Hook

**File**: `hooks/useFiles.ts`

This custom hook owns all file-related state and provides methods to the page.

### State

| State Variable    | Type                    | Initial   | Purpose                                    |
|-------------------|-------------------------|-----------|--------------------------------------------|
| `files`           | `UploadedFile[]`        | `[]`      | Current file list from server               |
| `loading`         | `boolean`               | `false`   | Loading indicator for any async operation    |
| `error`           | `string | null`         | `null`    | Error message for inline banner              |
| `uploadProgress`  | `number | null`         | `null`    | Upload progress percentage (0–100)           |

### Methods

| Method                  | Calls                                | Side Effects                           |
|-------------------------|--------------------------------------|----------------------------------------|
| `refresh()`             | `GET /api/files`                     | Updates `files` state                  |
| `uploadFiles(files)`    | `POST /api/files/upload`             | Sets progress, refreshes on success    |
| `downloadFile(id)`      | `GET /api/files/:id/download`        | Creates blob URL, triggers `<a>` click |
| `deleteFile(id)`        | `DELETE /api/files/:id`              | Refreshes list on success              |
| `deleteAllFiles()`      | `DELETE /api/files`                  | Clears files, shows dropzone           |

### Initialization

On mount, `useFiles` calls `refresh()` to populate the table from the server.

---

## Page Logic — FileUploadPage.tsx

### Upload Flow

1. User clicks "Add files" → Ark UI `FileUpload.Trigger` opens the native file picker
2. Files accepted → `onFileAccept({ acceptedFiles })` fires
3. `handleUpload(acceptedFiles)` called:
   - Calls `useFiles.uploadFiles(acceptedFiles)`
   - On success, increments `uploadKey` state (forces Ark UI `FileUpload.Root` to remount, clearing its internal selection)
4. During upload, Axios `onUploadProgress` updates `uploadProgress` state
5. Progress bar animates from 0% → 100% via `motion.div` width transition
6. On success, `uploadProgress` resets to null, `refresh()` repopulates table
7. New rows fade in via `AnimatePresence` + `motion.div` `initial/animate/exit`

### Drag-and-Drop

The `FileDropzone` component wraps Ark UI's `FileUpload.Dropzone`. It is displayed
only when the `files` array is empty. It accepts the same MIME types and limits
defined in `file-upload.schema.ts`.

### Error Display

Errors are shown as an inline red banner below the upload area — not as toasts.
The banner uses Tailwind classes: `bg-red-950 border border-red-800 text-red-300`.

---

## API Service — fileService.ts

**File**: `services/fileService.ts`

### Configuration

- Base URL: `/api` (proxied to backend by Vite dev server)
- Timeout: 120,000 ms (2 minutes — for large file uploads)

### Methods

| Method                                    | HTTP                          | Content-Type               |
|-------------------------------------------|-------------------------------|----------------------------|
| `uploadFiles(files, onProgress)`          | `POST /api/files/upload`      | `multipart/form-data`      |
| `listFiles()`                             | `GET /api/files`              | —                          |
| `downloadFile(id)`                        | `GET /api/files/:id/download` | `blob` response type       |
| `deleteFile(id)`                          | `DELETE /api/files/:id`       | —                          |
| `deleteAllFiles()`                        | `DELETE /api/files`           | —                          |

### Upload Progress

`uploadFiles` accepts an `onProgress` callback that receives the percentage (0–100)
from Axios `onUploadProgress`. The hook passes `setUploadProgress` as this callback.

### Download Flow

`downloadFile` requests the binary as a blob, creates a temporary object URL via
`URL.createObjectURL`, programmatically creates an `<a>` element with
`download` attribute, clicks it, then revokes the URL.

---

## Validation — file-upload.schema.ts

**File**: `validators/file-upload.schema.ts`

Mirrors the backend `FileUploadConstraints.java` exactly. These are the
**single source of truth** for the frontend:

| Constant         | Value                | Notes                            |
|------------------|----------------------|----------------------------------|
| `ALLOWED_MIMES`  | 17 MIME types        | Same whitelist as backend        |
| `MAX_FILE_SIZE`  | 104,857,600 (100 MB) | Per-file maximum                 |
| `MAX_FILES`      | 10                   | Per-upload maximum               |

### MIME Whitelist (17 types)

- image/jpeg, image/png, image/gif, image/webp
- application/pdf
- application/zip, application/x-zip-compressed
- application/vnd.ms-excel, application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
- application/msword, application/vnd.openxmlformats-officedocument.wordprocessingml.document
- audio/mpeg, audio/wav
- video/mp4, video/quicktime
- text/plain, text/csv

---

## Component Details

### FileTypeIcon.tsx

Maps file MIME type and extension to the appropriate lucide-react icon:

| MIME / Extension           | Icon             |
|----------------------------|------------------|
| PDF / DOC / DOCX           | `FileText`       |
| ZIP / RAR / x-zip          | `FileArchive`    |
| XLS / XLSX / spreadsheetml | `FileSpreadsheet`|
| video/* / .mp4 / .mov      | `Video`          |
| audio/* / .mp3 / .wav      | `Headphones`     |
| image/*                    | `Image`          |
| Default                    | `File`           |

### FileDropzone.tsx

Wraps `FileUpload.Dropzone` from `@ark-ui/react/file-upload`. Displays a dashed
border area with an upload prompt. Only visible when the file list is empty.

### FileTableRow.tsx

Renders a single file row as a `motion.div` with fade-in/out animation
(`initial`, `animate`, `exit` props via `AnimatePresence`). Displays:
- File type icon (via `FileTypeIcon`)
- File name (originalname)
- Type label (extension extracted from MIME or filename)
- Formatted size (human-readable bytes)
- Download action icon
- Delete action icon

### FileTable.tsx

Container that renders:
- Table header row (NAME | TYPE | SIZE | ACTIONS)
- `AnimatePresence` wrapping all `FileTableRow` components
- Falls back to `FileDropzone` when the file list is empty

---

## Dark Theme Colour Reference

| Element           | Tailwind Classes                                                |
|-------------------|-----------------------------------------------------------------|
| Page background   | `bg-[#0f1117]`                                                  |
| Table container   | `bg-[#161b27]` + `border border-gray-700 rounded-lg`           |
| Table header row  | `bg-[#1a2035]` + `text-gray-400 text-xs uppercase tracking-wide`|
| Table data row    | `border-b border-gray-700 text-gray-100`                        |
| Action icons      | `text-gray-500 hover:text-gray-300` / `hover:text-red-400`     |
| Buttons           | `border-gray-600 bg-transparent text-gray-300 hover:bg-gray-800`|
| Dropzone          | `bg-[#161b27] hover:bg-[#1a2035] border-dashed border-gray-600`|
| Error banner      | `bg-red-950 border border-red-800 text-red-300`                 |
| Progress bar bg   | `bg-gray-700`                                                   |
| Progress bar fill | `bg-blue-500`                                                   |

---

## Vite Configuration

### Dev Server Proxy

```
/api → http://localhost:8080  (Spring Boot default port)
```

All Axios requests with `baseURL: '/api'` are transparently forwarded to the
Spring Boot backend during development. In production, configure a reverse proxy
(nginx, etc.) to achieve the same routing.

### Path Alias

`@` resolves to `frontend/src/` — all internal imports use `@/` prefix.

---

## Key Frontend Rules

1. **TypeScript strict mode** — no `any`; all component props fully typed
2. **`@` alias** for all imports — never use relative `../../../` paths
3. **Ark UI reset pattern** — reset `FileUpload.Root` with `key={uploadKey}`; increment after each successful upload
4. **`motion/react` imports** — use `motion`, `AnimatePresence` from `motion/react`; never from `framer-motion`
5. **shadcn primitives** at `src/app/components/ui/` — never overwrite or move them
6. **Module components** in `src/components/file-upload/` — separate from shadcn
7. **No direct DB interaction** — frontend is completely database-agnostic; it talks only to the REST API
