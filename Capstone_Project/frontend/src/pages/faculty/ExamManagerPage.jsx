import React, { useEffect, useState } from 'react';
import { Plus, Calendar, Clock, ClipboardList, Users } from 'lucide-react';
import { examApi, questionApi, authApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Button, Input, Select, Textarea, Badge, Modal, EmptyState } from '../../components/UI';

export default function ExamManagerPage() {
  const toast = useToast();
  const [exams, setExams] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [questions, setQuestions] = useState([]);
  const [students, setStudents] = useState([]);
  const [modalOpen, setModalOpen] = useState(false);

  const nowIso = new Date().toISOString().slice(0, 16);
  const laterIso = new Date(Date.now() + 2 * 3600_000).toISOString().slice(0, 16);

  const [form, setForm] = useState({
    title: '',
    description: '',
    subjectId: '',
    durationMinutes: 60,
    totalMarks: 100,
    passingMarks: 40,
    negativeMarking: false,
    negativeMarks: 0.25,
    randomizeQuestions: true,
    randomizeOptions: true,
    startsAt: nowIso,
    endsAt: laterIso,
    selectedQuestions: [],
    selectedStudents: [],
  });

  const load = () => {
    Promise.allSettled([
      examApi.list(),
      questionApi.listSubjects(),
      questionApi.listQuestions(),
      authApi.directory(),
    ]).then(([e, s, q, u]) => {
      if (e.status === 'fulfilled') setExams(e.value);
      if (s.status === 'fulfilled') {
        setSubjects(s.value);
        if (s.value.length && !form.subjectId) setForm((f) => ({ ...f, subjectId: s.value[0].id }));
      }
      if (q.status === 'fulfilled') setQuestions(q.value);
      if (u.status === 'fulfilled') {
        setStudents(u.value.filter((x) => x.roles?.includes('STUDENT')));
      }
    });
  };

  useEffect(load, []);

  const toggleItem = (key, id) => {
    setForm((prev) => ({
      ...prev,
      [key]: prev[key].includes(id) ? prev[key].filter((x) => x !== id) : [...prev[key], id],
    }));
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    if (form.selectedQuestions.length === 0) {
      toast.error('Select at least one question for this examination.');
      return;
    }
    try {
      const payload = {
        title: form.title,
        description: form.description,
        subjectId: form.subjectId,
        durationMinutes: Number(form.durationMinutes),
        totalMarks: Number(form.totalMarks),
        passingMarks: Number(form.passingMarks),
        negativeMarking: form.negativeMarking,
        negativeMarks: form.negativeMarking ? Number(form.negativeMarks) : 0,
        randomizeQuestions: form.randomizeQuestions,
        randomizeOptions: form.randomizeOptions,
        startsAt: new Date(form.startsAt).toISOString(),
        endsAt: new Date(form.endsAt).toISOString(),
        questions: form.selectedQuestions.map((id) => {
          const q = questions.find((x) => x.id === id);
          return { questionId: id, marks: q?.marks || 1 };
        }),
        studentIds: form.selectedStudents,
        batchIds: [],
      };
      await examApi.create(payload);
      toast.success('Examination scheduled and assigned students notified!');
      setModalOpen(false);
      load();
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  return (
    <div>
      <PageHeader
        title="Examination Manager"
        description="Schedule examinations, assign questions & student groups, and configure timers and negative marking."
        actions={
          <Button onClick={() => setModalOpen(true)} disabled={!subjects.length}>
            <Plus className="h-4 w-4" /> Create Examination
          </Button>
        }
      />

      {exams.length === 0 ? (
        <EmptyState
          icon={ClipboardList}
          title="No examinations scheduled"
          description="Create your first examination with MCQs or coding problems."
          action={<Button onClick={() => setModalOpen(true)} disabled={!subjects.length}><Plus className="h-4 w-4" /> Schedule Exam</Button>}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {exams.map((exam) => (
            <Card key={exam.id} className="p-5 space-y-3 hover:shadow-md transition">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h3 className="text-base font-semibold">{exam.title}</h3>
                  {exam.description && <p className="mt-1 text-xs text-slate-500">{exam.description}</p>}
                </div>
                <Badge variant={exam.status === 'ACTIVE' ? 'emerald' : 'indigo'}>{exam.status}</Badge>
              </div>
              <div className="flex flex-wrap gap-3 text-xs text-slate-500">
                <span className="inline-flex items-center gap-1"><Clock className="h-3.5 w-3.5" /> {exam.durationMinutes} min</span>
                <span className="inline-flex items-center gap-1"><ClipboardList className="h-3.5 w-3.5" /> {exam.questions?.length ?? 0} questions</span>
                <span className="inline-flex items-center gap-1"><Calendar className="h-3.5 w-3.5" /> {new Date(exam.startsAt).toLocaleString()}</span>
              </div>
              <div className="flex flex-wrap gap-1.5 pt-1">
                <Badge variant="slate">{exam.totalMarks} total marks</Badge>
                <Badge variant="slate">Pass: {exam.passingMarks}</Badge>
                {exam.negativeMarking && <Badge variant="amber">Negative: -{exam.negativeMarks}</Badge>}
                {exam.randomizeQuestions && <Badge variant="blue">Randomized</Badge>}
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Create & Schedule Examination" maxWidth="max-w-3xl">
        <form onSubmit={handleCreate} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Input label="Examination title" required placeholder="Midterm Assessment — 60 Questions" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
            <Select label="Subject" value={form.subjectId} onChange={(e) => setForm({ ...form, subjectId: e.target.value })}>
              {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
            </Select>
          </div>
          <Textarea label="Description" rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />

          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
            <Input label="Duration (min)" type="number" min="1" value={form.durationMinutes} onChange={(e) => setForm({ ...form, durationMinutes: e.target.value })} />
            <Input label="Total marks" type="number" min="1" value={form.totalMarks} onChange={(e) => setForm({ ...form, totalMarks: e.target.value })} />
            <Input label="Passing marks" type="number" min="0" value={form.passingMarks} onChange={(e) => setForm({ ...form, passingMarks: e.target.value })} />
            <Input label="Neg. penalty" type="number" step="0.25" min="0" disabled={!form.negativeMarking} value={form.negativeMarks} onChange={(e) => setForm({ ...form, negativeMarks: e.target.value })} />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Input label="Start time" type="datetime-local" required value={form.startsAt} onChange={(e) => setForm({ ...form, startsAt: e.target.value })} />
            <Input label="End time" type="datetime-local" required value={form.endsAt} onChange={(e) => setForm({ ...form, endsAt: e.target.value })} />
          </div>

          <div className="flex flex-wrap gap-5 text-xs font-medium">
            <label className="flex items-center gap-2"><input type="checkbox" checked={form.negativeMarking} onChange={(e) => setForm({ ...form, negativeMarking: e.target.checked })} className="accent-indigo-600" /> Negative marking</label>
            <label className="flex items-center gap-2"><input type="checkbox" checked={form.randomizeQuestions} onChange={(e) => setForm({ ...form, randomizeQuestions: e.target.checked })} className="accent-indigo-600" /> Randomize questions</label>
            <label className="flex items-center gap-2"><input type="checkbox" checked={form.randomizeOptions} onChange={(e) => setForm({ ...form, randomizeOptions: e.target.checked })} className="accent-indigo-600" /> Randomize options</label>
          </div>

          <div className="space-y-2">
            <p className="text-xs font-semibold">Select Questions ({form.selectedQuestions.length} selected)</p>
            <div className="max-h-40 overflow-y-auto rounded-xl border border-slate-200 p-2 space-y-1 dark:border-slate-800">
              {questions.map((q) => (
                <label key={q.id} className="flex items-start gap-2 rounded-lg p-2 hover:bg-slate-50 dark:hover:bg-slate-800/50 cursor-pointer text-xs">
                  <input type="checkbox" checked={form.selectedQuestions.includes(q.id)} onChange={() => toggleItem('selectedQuestions', q.id)} className="mt-0.5 accent-indigo-600" />
                  <span className="flex-1 line-clamp-1">{q.prompt}</span>
                  <Badge variant="slate">{q.marks}m</Badge>
                </label>
              ))}
              {questions.length === 0 && <p className="p-3 text-center text-xs text-slate-400">Add questions in Question Bank first.</p>}
            </div>
          </div>

          <div className="space-y-2">
            <p className="text-xs font-semibold flex items-center gap-1.5">
              <Users className="h-3.5 w-3.5" /> Assign Students ({form.selectedStudents.length} selected — leave empty to allow all)
            </p>
            <div className="max-h-32 overflow-y-auto rounded-xl border border-slate-200 p-2 space-y-1 dark:border-slate-800">
              {students.map((st) => (
                <label key={st.id} className="flex items-center gap-2 rounded-lg p-1.5 hover:bg-slate-50 dark:hover:bg-slate-800/50 cursor-pointer text-xs">
                  <input type="checkbox" checked={form.selectedStudents.includes(st.id)} onChange={() => toggleItem('selectedStudents', st.id)} className="accent-indigo-600" />
                  <span>{st.fullName}</span>
                  <span className="text-slate-400">({st.email})</span>
                </label>
              ))}
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit">Schedule & Notify</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
