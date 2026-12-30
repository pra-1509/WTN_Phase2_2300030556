import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { ThemeProvider } from './context/ThemeContext';
import { ToastProvider } from './context/ToastContext';
import { AuthProvider, useAuth } from './context/AuthContext';
import { NotificationProvider } from './context/NotificationContext';
import ProtectedRoute from './components/ProtectedRoute';
import AppLayout from './components/AppLayout';

import LoginPage from './pages/auth/LoginPage';
import RegisterPage from './pages/auth/RegisterPage';
import AdminDashboard from './pages/admin/AdminDashboard';
import AdminUsersPage from './pages/admin/AdminUsersPage';
import AdminSubjectsPage from './pages/admin/AdminSubjectsPage';
import AdminAnalyticsPage from './pages/admin/AdminAnalyticsPage';
import FacultyDashboard from './pages/faculty/FacultyDashboard';
import QuestionBankPage from './pages/faculty/QuestionBankPage';
import ExamManagerPage from './pages/faculty/ExamManagerPage';
import ProctoringReviewPage from './pages/faculty/ProctoringReviewPage';
import FacultyResultsPage from './pages/faculty/FacultyResultsPage';
import StudentDashboard from './pages/student/StudentDashboard';
import StudentExamsPage from './pages/student/StudentExamsPage';
import ExamRunnerPage from './pages/student/ExamRunnerPage';
import StudentResultsPage from './pages/student/StudentResultsPage';
import AdaptivePracticePage from './pages/student/AdaptivePracticePage';
import LeaderboardPage from './pages/student/LeaderboardPage';
import NotificationsPage from './pages/shared/NotificationsPage';
import ProfilePage from './pages/shared/ProfilePage';

function HomeRedirect() {
  const { user, loading, primaryRole } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={primaryRole === 'ADMIN' ? '/admin' : primaryRole === 'FACULTY' ? '/faculty' : '/student'} replace />;
}

export default function App() {
  return (
    <ThemeProvider>
      <ToastProvider>
        <AuthProvider>
          <NotificationProvider>
            <BrowserRouter>
              <Routes>
                <Route path="/login" element={<LoginPage />} />
                <Route path="/register" element={<RegisterPage />} />
                <Route path="/" element={<HomeRedirect />} />

                <Route element={<ProtectedRoute roles={['STUDENT']} />}>
                  <Route path="/exam/:examId" element={<ExamRunnerPage />} />
                </Route>

                <Route element={<ProtectedRoute />}>
                  <Route element={<AppLayout />}>
                    <Route path="/notifications" element={<NotificationsPage />} />
                    <Route path="/profile" element={<ProfilePage />} />
                    <Route path="/student/leaderboard" element={<LeaderboardPage />} />

                    <Route element={<ProtectedRoute roles={['ADMIN']} />}>
                      <Route path="/admin" element={<AdminDashboard />} />
                      <Route path="/admin/users" element={<AdminUsersPage />} />
                      <Route path="/admin/subjects" element={<AdminSubjectsPage />} />
                      <Route path="/admin/analytics" element={<AdminAnalyticsPage />} />
                    </Route>

                    <Route element={<ProtectedRoute roles={['FACULTY', 'ADMIN']} />}>
                      <Route path="/faculty" element={<FacultyDashboard />} />
                      <Route path="/faculty/questions" element={<QuestionBankPage />} />
                      <Route path="/faculty/exams" element={<ExamManagerPage />} />
                      <Route path="/faculty/proctoring" element={<ProctoringReviewPage />} />
                      <Route path="/faculty/results" element={<FacultyResultsPage />} />
                    </Route>

                    <Route element={<ProtectedRoute roles={['STUDENT']} />}>
                      <Route path="/student" element={<StudentDashboard />} />
                      <Route path="/student/exams" element={<StudentExamsPage />} />
                      <Route path="/student/results" element={<StudentResultsPage />} />
                      <Route path="/student/adaptive" element={<AdaptivePracticePage />} />
                    </Route>
                  </Route>
                </Route>

                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
            </BrowserRouter>
          </NotificationProvider>
        </AuthProvider>
      </ToastProvider>
    </ThemeProvider>
  );
}
