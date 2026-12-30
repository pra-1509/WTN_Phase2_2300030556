import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import Editor from '@monaco-editor/react';
import {
  Clock,
  Flag,
  ChevronLeft,
  ChevronRight,
  Send,
  Play,
  ShieldCheck,
  Camera,
  CameraOff,
  Wifi,
  WifiOff,
  CheckCircle2,
  AlertTriangle,
} from 'lucide-react';
import { examApi, questionApi, assessmentApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { useTheme } from '../../context/ThemeContext';
import { getApiError } from '../../api/client';
import { Button, Badge, Card, Modal } from '../../components/UI';

const STARTER_CODE = {
  JAVA: `import java.util.*;\n\npublic class Solution {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        // Write your solution here\n    }\n}\n`,
  PYTHON: `import sys\n\ndef solve():\n    data = sys.stdin.read().strip()\n    # Write your solution here\n\nif __name__ == "__main__":\n    solve()\n`,
  CPP: `#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    // Write your solution here\n    return 0;\n}\n`,
};

export default function ExamRunnerPage() {
  const { examId } = useParams();
  const navigate = useNavigate();
  const toast = useToast();
  const { dark } = useTheme();

  const [exam, setExam] = useState(null);
  const [attempt, setAttempt] = useState(null);
  const [questions, setQuestions] = useState([]);
  const [currentIdx, setCurrentIdx] = useState(0);
  const [answers, setAnswers] = useState({});
  const [marked, setMarked] = useState({});
  const [language, setLanguage] = useState('PYTHON');
  const [codeMap, setCodeMap] = useState({});
  const [runOutput, setRunOutput] = useState(null);
  const [runningCode, setRunningCode] = useState(false);

  const [remainingSec, setRemainingSec] = useState(null);
  const [saving, setSaving] = useState(false);
  const [online, setOnline] = useState(navigator.onLine);
  const [pendingQueue, setPendingQueue] = useState([]);
  const [submitting, setSubmitting] = useState(false);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [error, setError] = useState('');

  const [consentModal, setConsentModal] = useState(true);
  const [webcamActive, setWebcamActive] = useState(false);
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const autoSubmittedRef = useRef(false);

  useEffect(() => {
    let active = true;
    async function init() {
      try {
        const [examData, attemptData] = await Promise.all([
          examApi.get(examId),
          examApi.startAttempt(examId),
        ]);
        if (!active) return;
        setExam(examData);
        setAttempt(attemptData);

        const qIds = (examData.questions || []).map((q) => q.questionId);
        const sanitized = await questionApi.listSanitized({
          subjectId: examData.subjectId,
          ids: qIds.length ? qIds : undefined,
        });
        if (!active) return;
        setQuestions(sanitized);

        const recovered = await assessmentApi.recoverAnswers(attemptData.id).catch(() => []);
        const recAnswers = {};
        const recMarked = {};
        recovered.forEach((a) => {
          recAnswers[a.questionId] = {
            selectedOptionIds: a.selectedOptionIds || [],
            answerText: a.answerText || '',
          };
          if (a.markedForReview) recMarked[a.questionId] = true;
        });
        setAnswers(recAnswers);
        setMarked(recMarked);

        const offsetMs = new Date(attemptData.serverTime).getTime() - Date.now();
        const targetMs = new Date(attemptData.deadlineAt).getTime();
        setRemainingSec(Math.max(0, Math.floor((targetMs - (Date.now() + offsetMs)) / 1000)));
      } catch (err) {
        setError(getApiError(err, 'Unable to start examination.'));
      }
    }
    init();
    return () => {
      active = false;
      if (streamRef.current) streamRef.current.getTracks().forEach((t) => t.stop());
    };
  }, [examId]);

  const submitExam = useCallback(async (isAuto = false) => {
    if (submitting || autoSubmittedRef.current) return;
    autoSubmittedRef.current = true;
    setSubmitting(true);
    try {
      await examApi.submitAttempt(examId);
      if (streamRef.current) streamRef.current.getTracks().forEach((t) => t.stop());
      toast.success(isAuto ? 'Time expired — exam auto-submitted!' : 'Examination submitted successfully!');
      navigate('/student/results');
    } catch (err) {
      autoSubmittedRef.current = false;
      toast.error(getApiError(err, 'Submission failed.'));
    } finally {
      setSubmitting(false);
      setConfirmOpen(false);
    }
  }, [examId, navigate, submitting, toast]);

  useEffect(() => {
    if (remainingSec === null) return;
    if (remainingSec <= 0) {
      submitExam(true);
      return;
    }
    const timer = setInterval(() => setRemainingSec((s) => (s !== null ? Math.max(0, s - 1) : null)), 1000);
    return () => clearInterval(timer);
  }, [remainingSec, submitExam]);

  useEffect(() => {
    const goOnline = () => {
      setOnline(true);
      toast.info('Back online — syncing saved answers...');
    };
    const goOffline = () => {
      setOnline(false);
      toast.error('Connection lost — answers are queued locally until you reconnect.');
    };
    window.addEventListener('online', goOnline);
    window.addEventListener('offline', goOffline);
    return () => {
      window.removeEventListener('online', goOnline);
      window.removeEventListener('offline', goOffline);
    };
  }, [toast]);

  useEffect(() => {
    if (!online || pendingQueue.length === 0) return;
    const flush = async () => {
      const copy = [...pendingQueue];
      setPendingQueue([]);
      for (const payload of copy) {
        try {
          await assessmentApi.saveAnswer(payload);
        } catch {
          setPendingQueue((prev) => [...prev, payload]);
        }
      }
    };
    flush();
  }, [online, pendingQueue]);

  useEffect(() => {
    if (!attempt || consentModal) return;
    const logEvent = (eventType, severity, details) => {
      assessmentApi
        .recordProctorEvent({
          examId,
          attemptId: attempt.id,
          eventType,
          severity,
          details,
          occurredAt: new Date().toISOString(),
        })
        .catch(() => {});
    };
    const onVisibility = () => {
      if (document.hidden) logEvent('TAB_SWITCH', 'MEDIUM', 'Browser tab switched away during active exam');
    };
    const onBlur = () => {
      logEvent('WINDOW_BLUR', 'LOW', 'Browser window lost focus');
    };
    document.addEventListener('visibilitychange', onVisibility);
    window.addEventListener('blur', onBlur);
    return () => {
      document.removeEventListener('visibilitychange', onVisibility);
      window.removeEventListener('blur', onBlur);
    };
  }, [attempt, examId, consentModal]);

  const enableWebcam = async () => {
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ video: true });
      streamRef.current = stream;
      if (videoRef.current) videoRef.current.srcObject = stream;
      setWebcamActive(true);
      toast.success('Optional webcam monitoring enabled with consent.');
    } catch {
      toast.error('Camera permission denied. Continuing without webcam.');
    } finally {
      setConsentModal(false);
    }
  };

  const persistAnswer = async (questionId, nextAnswer, isMarked) => {
    if (!attempt) return;
    const payload = {
      examId,
      attemptId: attempt.id,
      questionId,
      selectedOptionIds: nextAnswer.selectedOptionIds || [],
      answerText: nextAnswer.answerText || null,
      markedForReview: Boolean(isMarked),
    };
    setSaving(true);
    try {
      await assessmentApi.saveAnswer(payload);
    } catch {
      setPendingQueue((prev) => [...prev, payload]);
    } finally {
      setSaving(false);
    }
  };

  const currentQ = questions[currentIdx];

  const selectOption = (optionId) => {
    if (!currentQ) return;
    const existing = answers[currentQ.id]?.selectedOptionIds || [];
    const nextIds =
      currentQ.type === 'MULTIPLE_CHOICE'
        ? existing.includes(optionId)
          ? existing.filter((id) => id !== optionId)
          : [...existing, optionId]
        : [optionId];
    const nextAnswer = { selectedOptionIds: nextIds, answerText: null };
    setAnswers((prev) => ({ ...prev, [currentQ.id]: nextAnswer }));
    persistAnswer(currentQ.id, nextAnswer, marked[currentQ.id]);
  };

  const toggleMark = () => {
    if (!currentQ) return;
    const nextVal = !marked[currentQ.id];
    setMarked((prev) => ({ ...prev, [currentQ.id]: nextVal }));
    persistAnswer(currentQ.id, answers[currentQ.id] || { selectedOptionIds: [] }, nextVal);
  };

  const handleRunCode = async () => {
    if (!currentQ) return;
    setRunningCode(true);
    setRunOutput(null);
    const code = codeMap[`${currentQ.id}_${language}`] ?? STARTER_CODE[language];
    setRunOutput({
      status: 'LOCAL_EDIT_MODE',
      message: 'Execution is disabled in this deployment. Review the code and submit it for faculty evaluation.',
      sourceCode: code,
    });
    setRunningCode(false);
  };

  const handleSubmitCode = async () => {
    if (!currentQ || !attempt) return;
    const code = codeMap[`${currentQ.id}_${language}`] ?? STARTER_CODE[language];
    try {
      const res = await assessmentApi.submitProgramming({
        examId,
        attemptId: attempt.id,
        questionId: currentQ.id,
        language,
        sourceCode: code,
      });
      toast.success(`Code submission saved (status: ${res.status})`);
      setAnswers((prev) => ({ ...prev, [currentQ.id]: { selectedOptionIds: [], answerText: code } }));
      persistAnswer(currentQ.id, { selectedOptionIds: [], answerText: code }, marked[currentQ.id]);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const formatTimer = (sec) => {
    if (sec === null) return '--:--:--';
    const h = Math.floor(sec / 3600);
    const m = Math.floor((sec % 3600) / 60);
    const s = sec % 60;
    return [h, m, s].map((v) => String(v).padStart(2, '0')).join(':');
  };

  if (error) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 p-6 dark:bg-slate-950">
        <Card className="max-w-md p-8 text-center space-y-4">
          <AlertTriangle className="h-10 w-10 text-rose-500 mx-auto" />
          <h2 className="text-lg font-bold">Cannot Open Examination</h2>
          <p className="text-sm text-slate-500">{error}</p>
          <Button onClick={() => navigate('/student/exams')}>Back to Examinations</Button>
        </Card>
      </div>
    );
  }

  const answeredCount = questions.filter((q) => {
    const a = answers[q.id];
    return (a?.selectedOptionIds?.length > 0) || Boolean(a?.answerText);
  }).length;
  const markedCount = Object.values(marked).filter(Boolean).length;

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-950 flex flex-col">
      <header className="sticky top-0 z-20 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 bg-white/95 px-4 py-3 backdrop-blur dark:border-slate-800 dark:bg-slate-900/95 sm:px-6">
        <div>
          <h1 className="text-sm sm:text-base font-bold">{exam?.title || 'Loading examination...'}</h1>
          <div className="flex items-center gap-3 text-[11px] text-slate-500">
            <span className="inline-flex items-center gap-1">
              {online ? <Wifi className="h-3 w-3 text-emerald-500" /> : <WifiOff className="h-3 w-3 text-rose-500" />}
              {online ? (saving ? 'Autosaving...' : 'All changes saved') : `Offline (${pendingQueue.length} queued)`}
            </span>
            {webcamActive && <span className="inline-flex items-center gap-1 text-indigo-600"><Camera className="h-3 w-3" /> Camera on</span>}
          </div>
        </div>

        <div className="flex items-center gap-3">
          <div
            className={`flex items-center gap-2 rounded-xl px-3.5 py-2 font-mono text-sm font-bold ${
              remainingSec !== null && remainingSec < 300
                ? 'bg-rose-100 text-rose-700 animate-pulse dark:bg-rose-950 dark:text-rose-300'
                : 'bg-indigo-50 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300'
            }`}
          >
            <Clock className="h-4 w-4" />
            {formatTimer(remainingSec)}
          </div>
          <Button variant="danger" size="sm" onClick={() => setConfirmOpen(true)} disabled={submitting}>
            <Send className="h-3.5 w-3.5" /> Submit
          </Button>
        </div>
      </header>

      <div className="flex-1 mx-auto w-full max-w-7xl p-4 sm:p-6 grid grid-cols-1 lg:grid-cols-4 gap-6">
        <div className="lg:col-span-3 space-y-4">
          {currentQ ? (
            <Card className="p-6 space-y-5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Badge variant="indigo">Question {currentIdx + 1} of {questions.length}</Badge>
                  <Badge variant="blue">{currentQ.type}</Badge>
                  <Badge variant="slate">{currentQ.marks} marks</Badge>
                </div>
                <Button size="sm" variant={marked[currentQ.id] ? 'primary' : 'outline'} onClick={toggleMark}>
                  <Flag className="h-3.5 w-3.5" /> {marked[currentQ.id] ? 'Marked for Review' : 'Mark for Review'}
                </Button>
              </div>

              <p className="text-base font-medium leading-relaxed whitespace-pre-wrap">{currentQ.prompt}</p>

              {currentQ.type !== 'PROGRAMMING' ? (
                <div className="space-y-2.5">
                  {currentQ.options?.map((opt) => {
                    const selected = answers[currentQ.id]?.selectedOptionIds?.includes(opt.id);
                    return (
                      <button
                        key={opt.id}
                        onClick={() => selectOption(opt.id)}
                        className={`w-full flex items-center gap-3 rounded-xl border p-4 text-left text-sm transition cursor-pointer ${
                          selected
                            ? 'border-indigo-500 bg-indigo-50 ring-1 ring-indigo-500 dark:bg-indigo-950/60'
                            : 'border-slate-200 hover:bg-slate-50 dark:border-slate-800 dark:hover:bg-slate-800/50'
                        }`}
                      >
                        <span
                          className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-lg text-xs font-bold ${
                            selected ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200'
                          }`}
                        >
                          {opt.label}
                        </span>
                        <span className="flex-1">{opt.text}</span>
                        {selected && <CheckCircle2 className="h-4 w-4 text-indigo-600" />}
                      </button>
                    );
                  })}
                </div>
              ) : (
                <div className="space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex gap-1.5">
                      {['PYTHON', 'JAVA', 'CPP'].map((lang) => (
                        <button
                          key={lang}
                          onClick={() => setLanguage(lang)}
                          className={`rounded-lg px-3 py-1.5 text-xs font-semibold cursor-pointer ${
                            language === lang
                              ? 'bg-indigo-600 text-white'
                              : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300'
                          }`}
                        >
                          {lang}
                        </button>
                      ))}
                    </div>
                    <div className="flex gap-2">
                      <Button size="sm" variant="outline" onClick={handleRunCode} disabled={runningCode}>
                        <Play className="h-3.5 w-3.5" /> {runningCode ? 'Running...' : 'Run Sample'}
                      </Button>
                      <Button size="sm" onClick={handleSubmitCode}>Submit Code</Button>
                    </div>
                  </div>
                  <div className="overflow-hidden rounded-xl border border-slate-300 dark:border-slate-700">
                    <Editor
                      height="340px"
                      language={language === 'CPP' ? 'cpp' : language.toLowerCase()}
                      theme={dark ? 'vs-dark' : 'light'}
                      value={codeMap[`${currentQ.id}_${language}`] ?? STARTER_CODE[language]}
                      onChange={(val) => setCodeMap((prev) => ({ ...prev, [`${currentQ.id}_${language}`]: val ?? '' }))}
                      options={{ minimap: { enabled: false }, fontSize: 14, scrollBeyondLastLine: false }}
                    />
                  </div>
                  {currentQ.testCases?.length > 0 && (
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
                      <div className="rounded-xl bg-slate-100 p-3 dark:bg-slate-800">
                        <p className="font-semibold mb-1">Sample Input</p>
                        <pre className="font-mono whitespace-pre-wrap">{currentQ.testCases[0].input}</pre>
                      </div>
                      <div className="rounded-xl bg-slate-100 p-3 dark:bg-slate-800">
                        <p className="font-semibold mb-1">Expected Output</p>
                        <pre className="font-mono whitespace-pre-wrap">{currentQ.testCases[0].expectedOutput}</pre>
                      </div>
                    </div>
                  )}
                  {runOutput && (
                    <div className="rounded-xl border border-slate-200 bg-slate-900 p-4 text-xs text-slate-100 font-mono whitespace-pre-wrap">
                      Status: {runOutput.status}
                      {runOutput.message ? `\n${runOutput.message}` : ''}
                      {runOutput.passedTestCases !== undefined ? `\nPassed: ${runOutput.passedTestCases}/${runOutput.totalTestCases}` : ''}
                    </div>
                  )}
                </div>
              )}

              <div className="flex items-center justify-between border-t border-slate-100 pt-4 dark:border-slate-800">
                <Button variant="outline" disabled={currentIdx === 0} onClick={() => setCurrentIdx((i) => i - 1)}>
                  <ChevronLeft className="h-4 w-4" /> Previous
                </Button>
                <Button
                  disabled={currentIdx >= questions.length - 1}
                  onClick={() => setCurrentIdx((i) => i + 1)}
                >
                  Next <ChevronRight className="h-4 w-4" />
                </Button>
              </div>
            </Card>
          ) : (
            <Card className="p-12 text-center text-sm text-slate-400">Loading examination questions...</Card>
          )}
        </div>

        <div className="space-y-4">
          <Card className="p-5">
            <h2 className="text-sm font-semibold mb-3">Question Palette</h2>
            <div className="grid grid-cols-5 gap-2 mb-4">
              {questions.map((q, idx) => {
                const isAnswered = (answers[q.id]?.selectedOptionIds?.length > 0) || Boolean(answers[q.id]?.answerText);
                const isMarked = Boolean(marked[q.id]);
                const cls =
                  idx === currentIdx
                    ? 'ring-2 ring-indigo-600 bg-indigo-600 text-white'
                    : isMarked
                    ? 'bg-amber-100 text-amber-800 dark:bg-amber-900/60 dark:text-amber-200'
                    : isAnswered
                    ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-900/60 dark:text-emerald-200'
                    : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300';
                return (
                  <button
                    key={q.id}
                    onClick={() => setCurrentIdx(idx)}
                    className={`h-9 rounded-lg text-xs font-bold transition cursor-pointer ${cls}`}
                  >
                    {idx + 1}
                  </button>
                );
              })}
            </div>
            <div className="space-y-1.5 text-xs text-slate-500 border-t border-slate-100 pt-3 dark:border-slate-800">
              <div className="flex justify-between"><span>Answered</span><span className="font-semibold text-emerald-600">{answeredCount}</span></div>
              <div className="flex justify-between"><span>Unanswered</span><span className="font-semibold">{questions.length - answeredCount}</span></div>
              <div className="flex justify-between"><span>Marked for Review</span><span className="font-semibold text-amber-600">{markedCount}</span></div>
            </div>
          </Card>

          {webcamActive && (
            <Card className="p-3 overflow-hidden">
              <video ref={videoRef} autoPlay muted playsInline className="w-full rounded-xl bg-black aspect-video object-cover" />
              <p className="mt-2 text-center text-[11px] text-slate-500">Privacy-conscious local preview active</p>
            </Card>
          )}
        </div>
      </div>

      <Modal open={consentModal} onClose={() => setConsentModal(false)} title="Privacy-Conscious Exam Monitoring Consent" maxWidth="max-w-lg">
        <div className="space-y-4 text-sm text-slate-600 dark:text-slate-300">
          <div className="flex items-start gap-3 rounded-xl bg-indigo-50 p-3.5 dark:bg-indigo-950/40">
            <ShieldCheck className="h-5 w-5 text-indigo-600 shrink-0 mt-0.5" />
            <p className="text-xs leading-relaxed">
              Browser tab-switch and focus events are logged strictly as <strong>review flags</strong> for faculty. SmartAssess never automatically declares cheating.
            </p>
          </div>
          <p className="text-xs">
            Webcam monitoring is optional. You may proceed with or without enabling your camera.
          </p>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setConsentModal(false)}>
              <CameraOff className="h-4 w-4" /> Continue Without Camera
            </Button>
            <Button onClick={enableWebcam}>
              <Camera className="h-4 w-4" /> Enable Camera & Start
            </Button>
          </div>
        </div>
      </Modal>

      <Modal open={confirmOpen} onClose={() => setConfirmOpen(false)} title="Submit Examination?" maxWidth="max-w-md">
        <div className="space-y-4 text-sm">
          <p className="text-slate-600 dark:text-slate-300">
            You have answered <strong>{answeredCount}</strong> of <strong>{questions.length}</strong> questions ({markedCount} marked for review). Once submitted, your attempt cannot be reopened.
          </p>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setConfirmOpen(false)}>Keep Working</Button>
            <Button variant="danger" onClick={() => submitExam(false)} disabled={submitting}>
              {submitting ? 'Submitting...' : 'Confirm Submit'}
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
