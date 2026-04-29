import { FileUpload } from '@ark-ui/react/file-upload';
import { Upload } from 'lucide-react';

export function FileDropzone() {
  return (
    <FileUpload.Dropzone
      className="flex flex-col items-center justify-center gap-3 rounded-lg border border-dashed
                 border-gray-600 bg-[#161b27] px-6 py-16 text-center
                 transition-colors hover:bg-[#1a2035] cursor-pointer"
    >
      <Upload className="text-gray-500" size={40} />
      <div className="text-gray-400 text-sm">
        Drag and drop files here, or click "Add files" to browse
      </div>
      <div className="text-gray-600 text-xs">
        Max 10 files, 100 MB each
      </div>
    </FileUpload.Dropzone>
  );
}
