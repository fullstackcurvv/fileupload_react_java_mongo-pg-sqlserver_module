import axios from 'axios';

const api = axios.create({
  baseURL: '/api',
  timeout: 120000, // 2 minutes for large file uploads
});

export interface UploadedFile {
  id: string;
  originalname: string;
  filename: string;
  mimetype: string;
  size: number;
  createdAt: string;
  updatedAt: string;
}

interface ApiSuccessResponse<T> {
  success: true;
  data: T;
}

interface ApiMessageResponse {
  success: true;
  message: string;
}

/**
 * Upload files with progress tracking.
 * POST /api/files/upload (multipart/form-data, field: "files")
 */
export async function uploadFiles(
  files: File[],
  onProgress?: (percent: number) => void
): Promise<UploadedFile[]> {
  const formData = new FormData();
  files.forEach((file) => formData.append('files', file));

  const response = await api.post<ApiSuccessResponse<UploadedFile[]>>(
    '/files/upload',
    formData,
    {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (progressEvent) => {
        if (onProgress && progressEvent.total) {
          const percent = Math.round(
            (progressEvent.loaded * 100) / progressEvent.total
          );
          onProgress(percent);
        }
      },
    }
  );
  return response.data.data;
}

/**
 * List all files (newest first).
 * GET /api/files
 */
export async function listFiles(): Promise<UploadedFile[]> {
  const response =
    await api.get<ApiSuccessResponse<UploadedFile[]>>('/files');
  return response.data.data;
}

/**
 * Download a file as binary blob, then trigger browser download.
 * GET /api/files/:id/download
 */
export async function downloadFile(
  id: string,
  originalname: string
): Promise<void> {
  const response = await api.get(`/files/${id}/download`, {
    responseType: 'blob',
  });

  const url = URL.createObjectURL(response.data as Blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = originalname;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

/**
 * Delete a single file.
 * DELETE /api/files/:id
 */
export async function deleteFile(id: string): Promise<void> {
  await api.delete<ApiMessageResponse>(`/files/${id}`);
}

/**
 * Delete all files.
 * DELETE /api/files
 */
export async function deleteAllFiles(): Promise<void> {
  await api.delete<ApiMessageResponse>('/files');
}
