import React, { useEffect, useState } from 'react';
import { Plus, Upload, Sparkles, Trash2, Search, Brain, Check } from 'lucide-react';
import { questionApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Button, Input, Select, Textarea, Badge, Modal, EmptyState } from '../../components/UI';

const emptyMcq = (subjectId = '') => ({
  subjectId,
  categoryId: '',
  type: 'SINGLE_CHOICE',
  difficulty: 'MEDIUM',
  prompt: '',
  explanation: '',
  marks: 1,
  negativeMarks: 0,
  published: true,
  tagsText: '',
  options: [
    { label: 'A', text: '', correct: true },
    { label: 'B', text: '', correct: false },
    { label: 'C', text: '', correct: false },
    { label: 'D', text: '', correct: false },
  ],
  testCases: [{ input: '', expectedOutput: '', hidden: false }],
});

export default function QuestionBankPage() {
  const toast = useToast();
  const [questions, setQuestions] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [categories, setCategories] = useState([]);
  const [search, setSearch] = useState('');
  const [difficultyFilter, setDifficultyFilter] = useState('ALL');
  const [modalOpen, setModalOpen] = useState(false);
  const [aiModalOpen, setAiModalOpen] = useState(false);
  const [form, setForm] = useState(emptyMcq());
  const [aiForm, setAiForm] = useState({ subjectId: '', topic: '', difficulty: 'MEDIUM', count: 3 });
  const [aiDrafts, setAiDrafts] = useState([]);
  const [generating, setGenerating] = useState(false);

  const load = () => {
    Promise.all([
      questionApi.listQuestions(),
      questionApi.listSubjects(),
      questionApi.listCategories(),
    ])
      .then(([q, s, c]) => {
        setQuestions(q);
        setSubjects(s);
        setCategories(c);
        if (s.length && !form.subjectId) {
          setForm((f) => ({ ...f, subjectId: s[0].id }));
          setAiForm((f) => ({ ...f, subjectId: s[0].id }));
        }
      })
      .catch((err) => toast.error(getApiError(err)));
  };

  useEffect(load, []);

  const handleSave = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        subjectId: form.subjectId,
        categoryId: form.categoryId || null,
        type: form.type,
        difficulty: form.difficulty,
        prompt: form.prompt,
        explanation: form.explanation,
        marks: Number(form.marks),
        negativeMarks: Number(form.negativeMarks || 0),
        published: form.published,
        tags: form.tagsText.split(',').map((t) => t.trim()).filter(Boolean),
        options: form.type === 'PROGRAMMING' ? [] : form.options,
        testCases: form.type === 'PROGRAMMING' ? form.testCases : [],
      };
      await questionApi.createQuestion(payload);
      toast.success('Question saved to bank');
      setModalOpen(false);
      setForm(emptyMcq(subjects[0]?.id || ''));
      load();
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const handleImportCsv = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const count = await questionApi.importCsv(file);
      toast.success(`Imported ${count} questions from CSV`);
      load();
    } catch (err) {
      toast.error(getApiError(err));
    } finally {
      e.target.value = '';
    }
  };

  const handleGenerateAi = async (e) => {
    e.preventDefault();
    setGenerating(true);
    try {
      const drafts = await questionApi.generateDrafts({
        ...aiForm,
        count: Number(aiForm.count),
      });
      setAiDrafts(drafts);
      toast.info(`Generated ${drafts.length} draft questions. Review before saving.`);
    } catch (err) {
      toast.error(getApiError(err));
    } finally {
      setGenerating(false);
    }
  };

  const approveDraft = async (draft, index) => {
    try {
      await questionApi.createQuestion({
        subjectId: draft.subjectId,
        categoryId: null,
        type: draft.type,
        difficulty: draft.difficulty,
        prompt: draft.prompt,
        explanation: draft.explanation,
        marks: draft.marks,
        negativeMarks: draft.negativeMarks,
        published: true,
        tags: draft.tags,
        options: draft.options,
        testCases: [],
      });
      setAiDrafts((prev) => prev.filter((_, i) => i !== index));
      toast.success('Approved and added to question bank');
      load();
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const deleteQuestion = async (id) => {
    try {
      await questionApi.deleteQuestion(id);
      setQuestions((prev) => prev.filter((q) => q.id !== id));
      toast.success('Question deleted');
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const filtered = questions.filter((q) => {
    const matchesSearch = q.prompt?.toLowerCase().includes(search.toLowerCase());
    const matchesDiff = difficultyFilter === 'ALL' || q.difficulty === difficultyFilter;
    return matchesSearch && matchesDiff;
  });

  const subjectName = (id) => subjects.find((s) => s.id === id)?.code || '—';

  return (
    <div>
      <PageHeader
        title="Question Bank"
        description="Manage MCQ and programming questions, import CSV batches, or generate AI-assisted drafts for review."
        actions={
          <>
            <label className="cursor-pointer">
              <input type="file" accept=".csv" className="hidden" onChange={handleImportCsv} />
              <span className="inline-flex items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200">
                <Upload className="h-4 w-4" /> Import CSV
              </span>
            </label>
            <Button variant="outline" onClick={() => setAiModalOpen(true)} disabled={!subjects.length}>
              <Sparkles className="h-4 w-4 text-indigo-500" /> AI Question Generator
            </Button>
            <Button onClick={() => setModalOpen(true)} disabled={!subjects.length}>
              <Plus className="h-4 w-4" /> New Question
            </Button>
          </>
        }
      />

      <Card className="mb-5 p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="absolute left-3.5 top-2.5 h-4 w-4 text-slate-400" />
          <input
            placeholder="Search question prompts..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full rounded-xl border border-slate-300 bg-white pl-10 pr-4 py-2 text-sm focus:border-indigo-500 focus:outline-none dark:border-slate-700 dark:bg-slate-950"
          />
        </div>
        <select
          value={difficultyFilter}
          onChange={(e) => setDifficultyFilter(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
        >
          <option value="ALL">All Difficulties</option>
          <option value="EASY">Easy</option>
          <option value="MEDIUM">Medium</option>
          <option value="HARD">Hard</option>
        </select>
      </Card>

      {filtered.length === 0 ? (
        <EmptyState
          icon={Brain}
          title="No questions found"
          description={subjects.length ? 'Add questions manually, import CSV, or try the AI generator.' : 'Create a subject first from Admin > Subjects.'}
        />
      ) : (
        <div className="space-y-3">
          {filtered.map((q) => (
            <Card key={q.id} className="p-5 hover:shadow-md transition">
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-2 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge variant="indigo">{subjectName(q.subjectId)}</Badge>
                    <Badge variant="blue">{q.type}</Badge>
                    <Badge variant={q.difficulty === 'HARD' ? 'rose' : q.difficulty === 'MEDIUM' ? 'amber' : 'emerald'}>
                      {q.difficulty}
                    </Badge>
                    <span className="text-xs text-slate-500">{q.marks} marks</span>
                  </div>
                  <p className="text-sm font-medium leading-relaxed">{q.prompt}</p>
                  {q.tags?.length > 0 && (
                    <div className="flex flex-wrap gap-1.5">
                      {q.tags.map((t) => <span key={t} className="rounded bg-slate-100 px-2 py-0.5 text-[11px] text-slate-600 dark:bg-slate-800 dark:text-slate-300">#{t}</span>)}
                    </div>
                  )}
                </div>
                <button
                  onClick={() => deleteQuestion(q.id)}
                  className="rounded-lg p-2 text-slate-400 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/40"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Create Question" maxWidth="max-w-3xl">
        <form onSubmit={handleSave} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Select label="Subject" value={form.subjectId} onChange={(e) => setForm({ ...form, subjectId: e.target.value })}>
              {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
            </Select>
            <Select label="Type" value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
              <option value="SINGLE_CHOICE">Single Choice MCQ</option>
              <option value="MULTIPLE_CHOICE">Multiple Choice MCQ</option>
              <option value="PROGRAMMING">Programming</option>
            </Select>
            <Select label="Difficulty" value={form.difficulty} onChange={(e) => setForm({ ...form, difficulty: e.target.value })}>
              <option value="EASY">Easy</option>
              <option value="MEDIUM">Medium</option>
              <option value="HARD">Hard</option>
            </Select>
          </div>

          <Textarea label="Question Prompt" required rows={3} value={form.prompt} onChange={(e) => setForm({ ...form, prompt: e.target.value })} />

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Input label="Marks" type="number" step="0.25" min="0.25" value={form.marks} onChange={(e) => setForm({ ...form, marks: e.target.value })} />
            <Input label="Negative Marks" type="number" step="0.25" min="0" value={form.negativeMarks} onChange={(e) => setForm({ ...form, negativeMarks: e.target.value })} />
            <Input label="Tags (comma-separated)" placeholder="arrays, sorting" value={form.tagsText} onChange={(e) => setForm({ ...form, tagsText: e.target.value })} />
          </div>

          {form.type !== 'PROGRAMMING' ? (
            <div className="space-y-2">
              <p className="text-xs font-semibold text-slate-700 dark:text-slate-300">Answer Options (select correct answer(s))</p>
              {form.options.map((opt, idx) => (
                <div key={opt.label} className="flex items-center gap-2">
                  <input
                    type={form.type === 'SINGLE_CHOICE' ? 'radio' : 'checkbox'}
                    name="correctOption"
                    checked={opt.correct}
                    onChange={() => {
                      const next = form.options.map((o, i) =>
                        form.type === 'SINGLE_CHOICE'
                          ? { ...o, correct: i === idx }
                          : i === idx ? { ...o, correct: !o.correct } : o
                      );
                      setForm({ ...form, options: next });
                    }}
                    className="h-4 w-4 accent-indigo-600"
                  />
                  <span className="w-6 text-xs font-bold">{opt.label}.</span>
                  <input
                    required
                    value={opt.text}
                    onChange={(e) => {
                      const next = [...form.options];
                      next[idx] = { ...next[idx], text: e.target.value };
                      setForm({ ...form, options: next });
                    }}
                    placeholder={`Option ${opt.label}`}
                    className="flex-1 rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-sm dark:border-slate-700 dark:bg-slate-950"
                  />
                </div>
              ))}
            </div>
          ) : (
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold text-slate-700 dark:text-slate-300">Test Cases</p>
                <Button size="sm" variant="outline" onClick={() => setForm({ ...form, testCases: [...form.testCases, { input: '', expectedOutput: '', hidden: true }] })}>
                  <Plus className="h-3.5 w-3.5" /> Add Test Case
                </Button>
              </div>
              {form.testCases.map((tc, idx) => (
                <div key={idx} className="grid grid-cols-1 sm:grid-cols-2 gap-2 rounded-xl border border-slate-200 p-3 dark:border-slate-800">
                  <Input label={`Input #${idx + 1}`} required value={tc.input} onChange={(e) => {
                    const next = [...form.testCases]; next[idx] = { ...next[idx], input: e.target.value }; setForm({ ...form, testCases: next });
                  }} />
                  <Input label="Expected Output" required value={tc.expectedOutput} onChange={(e) => {
                    const next = [...form.testCases]; next[idx] = { ...next[idx], expectedOutput: e.target.value }; setForm({ ...form, testCases: next });
                  }} />
                  <label className="flex items-center gap-2 text-xs text-slate-600 dark:text-slate-400">
                    <input type="checkbox" checked={tc.hidden} onChange={(e) => {
                      const next = [...form.testCases]; next[idx] = { ...next[idx], hidden: e.target.checked }; setForm({ ...form, testCases: next });
                    }} /> Hidden test case
                  </label>
                </div>
              ))}
            </div>
          )}

          <Textarea label="Explanation (optional)" rows={2} value={form.explanation} onChange={(e) => setForm({ ...form, explanation: e.target.value })} />

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit">Save Question</Button>
          </div>
        </form>
      </Modal>

      <Modal open={aiModalOpen} onClose={() => setAiModalOpen(false)} title="Smart Question Generator (Draft Review)" maxWidth="max-w-3xl">
        <p className="mb-4 text-xs text-slate-500">
          Generated questions are strictly created as drafts for faculty review and are never auto-published.
        </p>
        <form onSubmit={handleGenerateAi} className="grid grid-cols-1 sm:grid-cols-4 gap-3 mb-5">
          <Select label="Subject" value={aiForm.subjectId} onChange={(e) => setAiForm({ ...aiForm, subjectId: e.target.value })}>
            {subjects.map((s) => <option key={s.id} value={s.id}>{s.code}</option>)}
          </Select>
          <Input label="Topic" required placeholder="Binary Trees" value={aiForm.topic} onChange={(e) => setAiForm({ ...aiForm, topic: e.target.value })} />
          <Select label="Difficulty" value={aiForm.difficulty} onChange={(e) => setAiForm({ ...aiForm, difficulty: e.target.value })}>
            <option value="EASY">Easy</option>
            <option value="MEDIUM">Medium</option>
            <option value="HARD">Hard</option>
          </Select>
          <Input label="Count" type="number" min="1" max="10" value={aiForm.count} onChange={(e) => setAiForm({ ...aiForm, count: e.target.value })} />
          <div className="sm:col-span-4 flex justify-end">
            <Button type="submit" disabled={generating}>
              <Sparkles className="h-4 w-4" /> {generating ? 'Generating...' : 'Generate Drafts'}
            </Button>
          </div>
        </form>

        <div className="space-y-3">
          {aiDrafts.map((draft, idx) => (
            <div key={idx} className="rounded-xl border border-indigo-200/70 bg-indigo-50/30 p-4 dark:border-indigo-900 dark:bg-indigo-950/20 space-y-2">
              <div className="flex items-center justify-between">
                <Badge variant="indigo">{draft.source}</Badge>
                <Button size="sm" onClick={() => approveDraft(draft, idx)}>
                  <Check className="h-3.5 w-3.5" /> Approve & Publish
                </Button>
              </div>
              <p className="text-sm font-medium">{draft.prompt}</p>
              <ul className="space-y-1 text-xs text-slate-600 dark:text-slate-300">
                {draft.options.map((o) => (
                  <li key={o.label} className={o.correct ? 'font-semibold text-emerald-600 dark:text-emerald-400' : ''}>
                    {o.label}. {o.text} {o.correct ? '(Correct)' : ''}
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>
      </Modal>
    </div>
  );
}
