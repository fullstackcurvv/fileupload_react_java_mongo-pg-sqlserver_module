import { useState, useCallback } from 'react';
import { FileUpload } from '@ark-ui/react/file-upload';
import { motion } from 'motion/react';
import { Upload, Trash2 } from 'lucide-react';
import { useFiles } from '@/hooks/useFiles';
import { FileTable } from '@/components/file-upload/FileTable';
import { ALLOWED_MIMES, MAX_FILE_SIZE, MAX_FILES } from '@/validators/file-upload.schema';

export function FileUploadPage() {
  const {
    files,
    error,
    uploadProgress,
    uploadFiles,
    downloadFile,
    deleteFile,
    deleteAllFiles,
  } = useFiles();

  const [uploadKey, setUploadKey] = useState(0);

  const handleUpload = useCallback(
    async (details: { files: File[] }) => {
      if (details.files.length === 0) return;
      await uploadFiles(details.files);
      setUploadKey((k) => k + 1);
    },
    [uploadFiles]
  );

  return (
    <div className="min-h-screen bg-[#0f1117] p-6">
      <div className="mx-auto max-w-4xl">
        {/* Header */}
        <div className="mb-6 flex items-center justify-between">
          <h1 className="text-xl font-semibold text-white">File Upload</h1>
        </div>

        {/* File Upload Root (Ark UI) */}
        <FileUpload.Root
          key={uploadKey}
          maxFiles={MAX_FILES}
          maxFileSize={MAX_FILE_SIZE}
          accept={Object.fromEntries(ALLOWED_MIMES.map((m) => [m, []]))}
          onFileAccept={(details) => {
            void handleUpload({ files: details.files });
          }}
        >
          <FileUpload.HiddenInput />

          {/* Controls row */}
          <div className="mb-4 flex items-center justify-between">
            <div className="text-sm text-gray-400">
              Files ({files.length})
            </div>
            <div className="flex gap-2">
              <FileUpload.Trigger
                className="flex items-center gap-2 rounded-md border border-gray-600 bg-transparent
                           px-4 py-2 text-sm text-gray-300 transition-colors hover:bg-gray-800"
              >
                <Upload size={16} />
                Add files
              </FileUpload.Trigger>
              {files.length > 0 && (
                <button
                  onClick={() => void deleteAllFiles()}
                  className="flex items-center gap-2 rounded-md border border-gray-600 bg-transparent
                             px-4 py-2 text-sm text-gray-300 transition-colors hover:bg-gray-800"
                >
                  <Trash2 size={16} />
                  Remove all
                </button>
              )}
            </div>
          </div>

          {/* Progress bar */}
          {uploadProgress !== null && (
            <div className="mb-4 h-2 w-full overflow-hidden rounded-full bg-gray-700">
              <motion.div
                className="h-full bg-blue-500"
                initial={{ width: '0%' }}
                animate={{ width: `${uploadProgress}%` }}
                transition={{ duration: 0.2 }}
              />
            </div>
          )}

          {/* Error banner */}
          {error && (
            <div className="mb-4 rounded-md border border-red-800 bg-red-950 px-4 py-3 text-sm text-red-300">
              {error}
            </div>
          )}

          {/* File table */}
          <FileTable
            files={files}
            onDownload={(id, name) => void downloadFile(id, name)}
            onDelete={(id) => void deleteFile(id)}
          />
        </FileUpload.Root>
      </div>
    </div>
  );
}
