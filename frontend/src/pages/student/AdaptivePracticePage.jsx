import React, { useEffect, useState } from 'react';
import { Sparkles, Play, ArrowRight, RotateCcw } from 'lucide-react';
import { questionApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Select, Button, Badge, EmptyState } from '../../components/UI';

const LEVELS = ['EASY', 'MEDIUM', 'HARD'];

export default function AdaptivePracticePage() {
  const toast = useToast();
  const [subjects, setSubjects] = useState([]);
  const [subjectId, setSubjectId] = useState('');
  const [difficulty, setDifficulty] = useState('EASY');
  const [questions, setQuestions] = useState([]);
  const [currentIdx, setCurrentIdx] = useState(0);
  const [selected, setSelected] = useState(null);
  const [streak, setStreak] = useState(0);
  const [history, setHistory] = useState([]);

  useEffect(() => {
    questionApi.listSubjects().then((list) => {
      setSubjects(list);
      if (list.length) setSubjectId(list[0].id);
    });
  }, []);

  const loadQuestions = async (level = difficulty) => {
    if (!subjectId) return;
    try {
      const qs = await questionApi.listAdaptive({ subjectId, difficulty: level, limit: 10 });
      setQuestions(qs.filter((q) => q.type !== 'PROGRAMMING'));
      setCurrentIdx(0);
      setSelected(null);
      if (qs.length === 0) toast.info(`No published ${level} questions found for this subject.`);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const advance = (confident) => {
    const q = questions[currentIdx];
    const levelIdx = LEVELS.indexOf(difficulty);
    const nextDiff = confident && levelIdx < 2 ? LEVELS[levelIdx + 1] : !confident && levelIdx > 0 ? LEVELS[levelIdx - 1] : difficulty;
    setHistory((h) => [...h, { prompt: q?.prompt?.slice(0, 48), difficulty, confident }]);
    setStreak((s) => (confident ? s + 1 : 0));
    setDifficulty(nextDiff);
    setSelected(null);
    if (currentIdx + 1 < questions.length) {
      setCurrentIdx((i) => i + 1);
    } else {
      loadQuestions(nextDiff);
    }
  };

  const current = questions[currentIdx];

  return (
    <div>
      <PageHeader
        title="Adaptive Practice Mode"
        description="Dynamic difficulty progression adapts between Easy, Medium, and Hard based on your confidence and accuracy."
        actions={
          <div className="flex items-center gap-2">
            <Badge variant={difficulty === 'HARD' ? 'rose' : difficulty === 'MEDIUM' ? 'amber' : 'emerald'}>
              Current Level: {difficulty}
            </Badge>
            <Badge variant="indigo">Streak: {streak}</Badge>
          </div>
        }
      />

      <Card className="mb-6 p-4 flex flex-col sm:flex-row sm:items-end gap-3">
        <div className="sm:w-72">
          <Select label="Choose Subject" value={subjectId} onChange={(e) => setSubjectId(e.target.value)}>
            {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
          </Select>
        </div>
        <div className="sm:w-44">
          <Select label="Starting Difficulty" value={difficulty} onChange={(e) => setDifficulty(e.target.value)}>
            {LEVELS.map((l) => <option key={l} value={l}>{l}</option>)}
          </Select>
        </div>
        <Button onClick={() => loadQuestions(difficulty)} disabled={!subjectId}>
          <Play className="h-4 w-4" /> Start Practice
        </Button>
      </Card>

      {!current ? (
        <EmptyState
          icon={Sparkles}
          title="Ready to practice?"
          description="Select a subject and starting difficulty to begin your personalized adaptive session."
        />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <Card className="p-6 lg:col-span-2 space-y-5">
            <div className="flex items-center justify-between">
              <Badge variant="indigo">Question {currentIdx + 1} of {questions.length}</Badge>
              <Badge variant={current.difficulty === 'HARD' ? 'rose' : current.difficulty === 'MEDIUM' ? 'amber' : 'emerald'}>
                {current.difficulty}
              </Badge>
            </div>
            <p className="text-base font-medium leading-relaxed">{current.prompt}</p>
            <div className="space-y-2.5">
              {current.options?.map((opt) => (
                <button
                  key={opt.id}
                  onClick={() => setSelected(opt.id)}
                  className={`w-full flex items-center gap-3 rounded-xl border p-3.5 text-left text-sm transition cursor-pointer ${
                    selected === opt.id
                      ? 'border-indigo-500 bg-indigo-50 dark:bg-indigo-950/50'
                      : 'border-slate-200 hover:bg-slate-50 dark:border-slate-800 dark:hover:bg-slate-800/50'
                  }`}
                >
                  <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-slate-100 text-xs font-bold dark:bg-slate-800">{opt.label}</span>
                  <span>{opt.text}</span>
                </button>
              ))}
            </div>
            <div className="flex flex-wrap justify-between gap-2 pt-3 border-t border-slate-100 dark:border-slate-800">
              <Button variant="outline" onClick={() => advance(false)}>
                <RotateCcw className="h-4 w-4" /> Needs Review (Step Down)
              </Button>
              <Button onClick={() => advance(true)} disabled={!selected}>
                Confident — Next <ArrowRight className="h-4 w-4" />
              </Button>
            </div>
          </Card>

          <Card className="p-5">
            <h3 className="text-sm font-semibold mb-3">Progression Log</h3>
            <div className="space-y-2 max-h-80 overflow-y-auto">
              {history.map((h, i) => (
                <div key={i} className="rounded-xl bg-slate-50 p-2.5 text-xs dark:bg-slate-800/60 flex items-center justify-between gap-2">
                  <span className="truncate">{h.prompt}...</span>
                  <Badge variant={h.confident ? 'emerald' : 'amber'}>{h.difficulty}</Badge>
                </div>
              ))}
              {history.length === 0 && <p className="text-xs text-slate-400">Your adaptive steps will appear here.</p>}
            </div>
          </Card>
        </div>
      )}
    </div>
  );
}
