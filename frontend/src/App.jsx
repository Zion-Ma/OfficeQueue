import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './AuthContext'
import { AppShell, ProtectedRoute } from './AppShell'
import LoginPage from './pages/LoginPage'
import CourseListPage from './pages/CourseListPage'
import QueuePage from './pages/QueuePage'
import FaqPage from './pages/FaqPage'
import DashboardPage from './pages/DashboardPage'
import './App.css'

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route element={<ProtectedRoute />}>
            <Route element={<AppShell />}>
              <Route path="/" element={<CourseListPage />} />
              <Route path="/courses/:courseId/queue" element={<QueuePage />} />
              <Route path="/courses/:courseId/faq" element={<FaqPage />} />
              <Route path="/courses/:courseId/dashboard" element={<DashboardPage />} />
            </Route>
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
