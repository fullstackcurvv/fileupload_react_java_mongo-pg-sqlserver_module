import {
  File,
  FileText,
  FileArchive,
  FileSpreadsheet,
  Video,
  Headphones,
  Image,
  type LucideIcon,
} from 'lucide-react';

interface FileTypeIconProps {
  mimetype: string;
  originalname: string;
  className?: string;
}

function getIconForFile(mimetype: string, originalname: string): LucideIcon {
  const ext = originalname.split('.').pop()?.toLowerCase() ?? '';

  // PDF / DOC / DOCX
  if (
    mimetype === 'application/pdf' ||
    mimetype === 'application/msword' ||
    mimetype ===
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document' ||
    ext === 'pdf' ||
    ext === 'doc' ||
    ext === 'docx'
  ) {
    return FileText;
  }

  // ZIP / RAR / archives
  if (
    mimetype === 'application/zip' ||
    mimetype === 'application/x-zip-compressed' ||
    ext === 'zip' ||
    ext === 'rar'
  ) {
    return FileArchive;
  }

  // XLS / XLSX / spreadsheets
  if (
    mimetype === 'application/vnd.ms-excel' ||
    mimetype ===
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' ||
    ext === 'xls' ||
    ext === 'xlsx'
  ) {
    return FileSpreadsheet;
  }

  // Video
  if (
    mimetype.startsWith('video/') ||
    ext === 'mp4' ||
    ext === 'mov'
  ) {
    return Video;
  }

  // Audio
  if (
    mimetype.startsWith('audio/') ||
    ext === 'mp3' ||
    ext === 'wav'
  ) {
    return Headphones;
  }

  // Image
  if (mimetype.startsWith('image/')) {
    return Image;
  }

  return File;
}

export function FileTypeIcon({ mimetype, originalname, className }: FileTypeIconProps) {
  const Icon = getIconForFile(mimetype, originalname);
  return <Icon className={className} size={18} />;
}
