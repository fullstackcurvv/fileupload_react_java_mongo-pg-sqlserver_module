/**
 * Validation constants — single source of truth for the frontend.
 * Mirrors backend FileUploadConstraints.java exactly.
 */

export const ALLOWED_MIMES = [
  // Images
  'image/jpeg',
  'image/png',
  'image/gif',
  'image/webp',
  // Documents
  'application/pdf',
  'application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  // Spreadsheets
  'application/vnd.ms-excel',
  'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  // Archives
  'application/zip',
  'application/x-zip-compressed',
  // Audio
  'audio/mpeg',
  'audio/wav',
  // Video
  'video/mp4',
  'video/quicktime',
  // Text
  'text/plain',
  'text/csv',
] as const;

export const MAX_FILE_SIZE = 100 * 1024 * 1024; // 100 MB
export const MAX_FILES = 10;

export type AllowedMimeType = (typeof ALLOWED_MIMES)[number];
