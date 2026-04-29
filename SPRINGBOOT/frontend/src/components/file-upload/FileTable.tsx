import { AnimatePresence } from 'motion/react';
import { FileTableRow } from '@/components/file-upload/FileTableRow';
import { FileDropzone } from '@/components/file-upload/FileDropzone';
import type { UploadedFile } from '@/services/fileService';

interface FileTableProps {
  files: UploadedFile[];
  onDownload: (id: string, originalname: string) => void;
  onDelete: (id: string) => void;
}

export function FileTable({ files, onDownload, onDelete }: FileTableProps) {
  if (files.length === 0) {
    return <FileDropzone />;
  }

  return (
    <div className="rounded-lg border border-gray-700 bg-[#161b27] overflow-hidden">
      {/* Header */}
      <div className="grid grid-cols-[1fr_100px_100px_100px] gap-4 bg-[#1a2035] px-4 py-3
                      text-gray-400 text-xs uppercase tracking-wide font-medium">
        <div>Name</div>
        <div>Type</div>
        <div>Size</div>
        <div className="text-center">Actions</div>
      </div>

      {/* Rows */}
      <AnimatePresence mode="popLayout">
        {files.map((file) => (
          <FileTableRow
            key={file.id}
            file={file}
            onDownload={onDownload}
            onDelete={onDelete}
          />
        ))}
      </AnimatePresence>
    </div>
  );
}
