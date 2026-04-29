import { motion } from 'motion/react';
import { Download, Trash2 } from 'lucide-react';
import { FileTypeIcon } from '@/components/file-upload/FileTypeIcon';
import type { UploadedFile } from '@/services/fileService';

interface FileTableRowProps {
  file: UploadedFile;
  onDownload: (id: string, originalname: string) => void;
  onDelete: (id: string) => void;
}

function formatFileSize(bytes: number): string {
  if (bytes === 0) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB'];
  const i = Math.floor(Math.log(bytes) / Math.log(1024));
  const size = (bytes / Math.pow(1024, i)).toFixed(i > 0 ? 1 : 0);
  return `${size} ${units[i]}`;
}

function getTypeLabel(originalname: string, mimetype: string): string {
  const ext = originalname.split('.').pop()?.toUpperCase();
  if (ext) return ext;
  const sub = mimetype.split('/').pop()?.toUpperCase();
  return sub ?? 'FILE';
}

export function FileTableRow({ file, onDownload, onDelete }: FileTableRowProps) {
  return (
    <motion.div
      layout
      initial={{ opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: -10 }}
      transition={{ duration: 0.2 }}
      className="grid grid-cols-[1fr_100px_100px_100px] items-center gap-4 border-b border-gray-700
                 px-4 py-3 text-gray-100"
    >
      {/* NAME */}
      <div className="flex items-center gap-3 min-w-0">
        <FileTypeIcon mimetype={file.mimetype} originalname={file.originalname} className="text-gray-400 shrink-0" />
        <span className="truncate text-sm">{file.originalname}</span>
      </div>

      {/* TYPE */}
      <div className="text-sm text-gray-400">
        {getTypeLabel(file.originalname, file.mimetype)}
      </div>

      {/* SIZE */}
      <div className="text-sm text-gray-400">
        {formatFileSize(file.size)}
      </div>

      {/* ACTIONS */}
      <div className="flex items-center gap-3 justify-center">
        <button
          onClick={() => onDownload(file.id, file.originalname)}
          className="text-gray-500 hover:text-gray-300 transition-colors"
          title="Download"
        >
          <Download size={16} />
        </button>
        <button
          onClick={() => onDelete(file.id)}
          className="text-gray-500 hover:text-red-400 transition-colors"
          title="Delete"
        >
          <Trash2 size={16} />
        </button>
      </div>
    </motion.div>
  );
}
