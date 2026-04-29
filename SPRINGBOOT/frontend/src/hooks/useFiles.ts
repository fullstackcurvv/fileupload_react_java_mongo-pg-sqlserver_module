import { useState, useEffect, useCallback } from 'react';
import {
  uploadFiles as apiUploadFiles,
  listFiles as apiListFiles,
  downloadFile as apiDownloadFile,
  deleteFile as apiDeleteFile,
  deleteAllFiles as apiDeleteAllFiles,
  type UploadedFile,
} from '@/services/fileService';
import axios from 'axios';

interface UseFilesReturn {
  files: UploadedFile[];
  loading: boolean;
  error: string | null;
  uploadProgress: number | null;
  refresh: () => Promise<void>;
  uploadFiles: (files: File[]) => Promise<void>;
  downloadFile: (id: string, originalname: string) => Promise<void>;
  deleteFile: (id: string) => Promise<void>;
  deleteAllFiles: () => Promise<void>;
}

export function useFiles(): UseFilesReturn {
  const [files, setFiles] = useState<UploadedFile[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [uploadProgress, setUploadProgress] = useState<number | null>(null);

  const refresh = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await apiListFiles();
      setFiles(data);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  // Load files on mount
  useEffect(() => {
    void refresh();
  }, [refresh]);

  const uploadFiles = useCallback(
    async (newFiles: File[]) => {
      try {
        setLoading(true);
        setError(null);
        setUploadProgress(0);
        await apiUploadFiles(newFiles, (percent) => setUploadProgress(percent));
        setUploadProgress(null);
        await refresh();
      } catch (err) {
        setUploadProgress(null);
        setError(extractErrorMessage(err));
      } finally {
        setLoading(false);
      }
    },
    [refresh]
  );

  const downloadFileHandler = useCallback(
    async (id: string, originalname: string) => {
      try {
        setError(null);
        await apiDownloadFile(id, originalname);
      } catch (err) {
        setError(extractErrorMessage(err));
      }
    },
    []
  );

  const deleteFileHandler = useCallback(
    async (id: string) => {
      try {
        setLoading(true);
        setError(null);
        await apiDeleteFile(id);
        await refresh();
      } catch (err) {
        setError(extractErrorMessage(err));
      } finally {
        setLoading(false);
      }
    },
    [refresh]
  );

  const deleteAllHandler = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      await apiDeleteAllFiles();
      await refresh();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [refresh]);

  return {
    files,
    loading,
    error,
    uploadProgress,
    refresh,
    uploadFiles,
    downloadFile: downloadFileHandler,
    deleteFile: deleteFileHandler,
    deleteAllFiles: deleteAllHandler,
  };
}

function extractErrorMessage(err: unknown): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as { message?: string } | undefined;
    if (data?.message) return data.message;
    return err.message;
  }
  if (err instanceof Error) return err.message;
  return 'An unexpected error occurred';
}
