import { api } from './client';

export const authApi = {
  register: (payload) => api.post('/api/v1/auth/register', payload).then((r) => r.data),
  login: (payload) => api.post('/api/v1/auth/login', payload).then((r) => r.data),
  logout: (refreshToken) => api.post('/api/v1/auth/logout', { refreshToken }),
  me: () => api.get('/api/v1/users/me').then((r) => r.data),
  updateProfile: (payload) => api.put('/api/v1/users/me', payload).then((r) => r.data),
  directory: () => api.get('/api/v1/users/directory').then((r) => r.data),
  adminListUsers: () => api.get('/api/v1/admin/users').then((r) => r.data),
  adminStats: () => api.get('/api/v1/admin/stats').then((r) => r.data),
  updateUserStatus: (id, status) =>
    api.patch(`/api/v1/admin/users/${id}/status`, { status }).then((r) => r.data),
  updateUserRoles: (id, roles) =>
    api.put(`/api/v1/admin/users/${id}/roles`, roles).then((r) => r.data),
};

export const questionApi = {
  listSubjects: () => api.get('/api/v1/subjects').then((r) => r.data),
  createSubject: (payload) => api.post('/api/v1/subjects', payload).then((r) => r.data),
  listCategories: () => api.get('/api/v1/categories').then((r) => r.data),
  createCategory: (payload) => api.post('/api/v1/categories', payload).then((r) => r.data),
  listQuestions: () => api.get('/api/v1/questions').then((r) => r.data),
  listSanitized: (params) => api.get('/api/v1/questions/sanitized', { params }).then((r) => r.data),
  listAdaptive: (params) => api.get('/api/v1/questions/adaptive', { params }).then((r) => r.data),
  createQuestion: (payload) => api.post('/api/v1/questions', payload).then((r) => r.data),
  updateQuestion: (id, payload) => api.put(`/api/v1/questions/${id}`, payload).then((r) => r.data),
  deleteQuestion: (id) => api.delete(`/api/v1/questions/${id}`),
  importCsv: (file) => {
    const form = new FormData();
    form.append('file', file);
    return api
      .post('/api/v1/questions/import', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data);
  },
  generateDrafts: (payload) =>
    api.post('/api/v1/questions/generate-draft', payload).then((r) => r.data),
};

export const examApi = {
  list: () => api.get('/api/v1/exams').then((r) => r.data),
  get: (id) => api.get(`/api/v1/exams/${id}`).then((r) => r.data),
  create: (payload) => api.post('/api/v1/exams', payload).then((r) => r.data),
  assignStudent: (examId, studentId) =>
    api.post(`/api/v1/exams/${examId}/assign/${studentId}`),
  startAttempt: (examId) => api.post(`/api/v1/exams/${examId}/attempt`).then((r) => r.data),
  submitAttempt: (examId) => api.post(`/api/v1/exams/${examId}/submit`).then((r) => r.data),
  myAttempts: () => api.get('/api/v1/exams/attempts/me').then((r) => r.data),
  examAttempts: (examId) => api.get(`/api/v1/exams/${examId}/attempts`).then((r) => r.data),
};

export const assessmentApi = {
  saveAnswer: (payload) => api.post('/api/v1/assessment/answers', payload).then((r) => r.data),
  recoverAnswers: (attemptId) =>
    api.get(`/api/v1/assessment/attempts/${attemptId}/answers`).then((r) => r.data),
  evaluateAttempt: (attemptId, questions) =>
    api.post(`/api/v1/assessment/attempts/${attemptId}/evaluate`, questions).then((r) => r.data),
  submitProgramming: (payload) =>
    api.post('/api/v1/assessment/programming/submissions', payload).then((r) => r.data),
  listProgrammingSubmissions: (attemptId) =>
    api.get(`/api/v1/assessment/attempts/${attemptId}/programming/submissions`).then((r) => r.data),
  evaluateProgramming: (submissionId, payload) =>
    api.patch(`/api/v1/assessment/programming/submissions/${submissionId}/evaluate`, payload).then((r) => r.data),
  recordProctorEvent: (payload) =>
    api.post('/api/v1/assessment/proctoring/events', payload).then((r) => r.data),
  listProctorEventsByAttempt: (attemptId) =>
    api.get(`/api/v1/assessment/proctoring/attempts/${attemptId}/events`).then((r) => r.data),
  listProctorEventsByExam: (examId) =>
    api.get(`/api/v1/assessment/proctoring/exams/${examId}/events`).then((r) => r.data),
  reviewProctorEvent: (eventId, reviewStatus) =>
    api.patch(`/api/v1/assessment/proctoring/events/${eventId}/review`, { reviewStatus }).then((r) => r.data),
};

export const resultApi = {
  generate: (payload) => api.post('/api/v1/results/generate', payload).then((r) => r.data),
  publish: (resultId) => api.post(`/api/v1/results/${resultId}/publish`).then((r) => r.data),
  publishAllForExam: (examId) =>
    api.post(`/api/v1/results/exams/${examId}/publish`).then((r) => r.data),
  examResults: (examId) => api.get(`/api/v1/results/exams/${examId}`).then((r) => r.data),
  rankings: (examId) => api.get(`/api/v1/results/exams/${examId}/rankings`).then((r) => r.data),
  myHistory: () => api.get('/api/v1/results/me').then((r) => r.data),
  studentPerformance: (studentId) =>
    api.get(`/api/v1/results/students/${studentId}/performance`).then((r) => r.data),
  downloadPdf: async (resultId) => {
    const response = await api.get(`/api/v1/results/${resultId}/pdf`, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `smartassess-result-${resultId}.pdf`);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};

export const analyticsApi = {
  platform: () => api.get('/api/v1/analytics/platform').then((r) => r.data),
  exam: (examId) => api.get(`/api/v1/analytics/exams/${examId}`).then((r) => r.data),
  leaderboard: (subjectId) =>
    api.get('/api/v1/analytics/leaderboard', { params: subjectId ? { subjectId } : {} }).then((r) => r.data),
  studentAiSummary: (studentId) =>
    api.get(`/api/v1/analytics/students/${studentId}/ai-summary`).then((r) => r.data),
};

export const notificationApi = {
  list: (unreadOnly = false) =>
    api.get('/api/v1/notifications', { params: { unreadOnly } }).then((r) => r.data),
  unreadCount: () => api.get('/api/v1/notifications/unread-count').then((r) => r.data),
  markRead: (id) => api.patch(`/api/v1/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.patch('/api/v1/notifications/read-all').then((r) => r.data),
  remove: (id) => api.delete(`/api/v1/notifications/${id}`),
  getPreferences: () => api.get('/api/v1/notifications/preferences').then((r) => r.data),
  updatePreferences: (payload) => api.put('/api/v1/notifications/preferences', payload).then((r) => r.data),
  announce: (payload) => api.post('/api/v1/notifications/announcements', payload).then((r) => r.data),
  emailLogs: () => api.get('/api/v1/notifications/emails/logs').then((r) => r.data),
  dispatchReminders: () => api.post('/api/v1/notifications/reminders/dispatch').then((r) => r.data),
};
