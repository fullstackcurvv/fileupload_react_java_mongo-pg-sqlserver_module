import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { FileUploadPage } from '@/pages/FileUploadPage';

export function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/files" element={<FileUploadPage />} />
        <Route path="*" element={<Navigate to="/files" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
