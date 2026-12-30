import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Brain, ClipboardList, ShieldAlert, FileCheck2, Plus, ArrowRight } from 'lucide-react';
import { questionApi, examApi } from '../../api/services';
import { Card, PageHeader, StatCard, Button, Badge, Skeleton } from '../../components/UI';

export default function FacultyDashboard() {
  const [loading, setLoading] = useState(true);
  const [questions, setQuestions] = useState([]);
  const [exams, setExams] = useState([]);
  const [subjects, setSubjects] = useState([]);

  useEffect(() => {
    Promise.allSettled([
      questionApi.listQuestions(),
      examApi.list(),
      questionApi.listSubjects(),
    ])
      .then(([q, e, s]) => {
        if (q.status === 'fulfilled') setQuestions(q.value);
        if (e.status === 'fulfilled') setExams(e.value);
        if (s.status === 'fulfilled') setSubjects(s.value);
      })
      .finally(() => setLoading(false));
  }, []);

  const mcqCount = questions.filter((q) => q.type !== 'PROGRAMMING').length;
  const codeCount = questions.filter((q) => q.type === 'PROGRAMMING').length;

  return (
    <div>
      <PageHeader
        title="Faculty Dashboard"
        description="Build question banks, schedule secure examinations, review proctoring flags, and analyze class performance."
        actions={
          <>
            <Link to="/faculty/questions">
              <Button variant="outline"><Brain className="h-4 w-4" /> Question Bank</Button>
            </Link>
            <Link to="/faculty/exams">
              <Button><Plus className="h-4 w-4" /> Schedule Exam</Button>
            </Link>
          </>
        }
      />

      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
          {[...Array(4)].map((_, i) => <Skeleton key={i} className="h-28" />)}
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
          <StatCard title="Question Bank" value={questions.length} subtitle={`${mcqCount} MCQ · ${codeCount} Coding`} icon={Brain} color="indigo" />
          <StatCard title="Scheduled Exams" value={exams.length} subtitle={`${exams.filter((e) => e.status === 'ACTIVE').length} active`} icon={ClipboardList} color="blue" />
          <StatCard title="Active Subjects" value={subjects.length} subtitle="Curriculum areas" icon={FileCheck2} color="emerald" />
          <StatCard title="Proctoring Queue" value="Review" subtitle="Human-verified flags only" icon={ShieldAlert} color="amber" />
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card className="p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold">Recent Examinations</h2>
            <Link to="/faculty/exams" className="text-xs font-semibold text-indigo-600 hover:underline dark:text-indigo-400">
              Manage all
            </Link>
          </div>
          <div className="space-y-3">
            {exams.slice(0, 5).map((exam) => (
              <div key={exam.id} className="flex items-center justify-between rounded-xl border border-slate-100 p-3.5 dark:border-slate-800">
                <div>
                  <p className="font-semibold text-sm">{exam.title}</p>
                  <p className="text-xs text-slate-500">
                    {exam.questions?.length ?? 0} questions · {exam.durationMinutes} min · {exam.totalMarks} marks
                  </p>
                </div>
                <Badge variant={exam.status === 'ACTIVE' ? 'emerald' : 'indigo'}>{exam.status}</Badge>
              </div>
            ))}
            {exams.length === 0 && <p className="py-6 text-center text-sm text-slate-400">No exams created yet.</p>}
          </div>
        </Card>

        <Card className="p-6">
          <h2 className="text-base font-semibold mb-4">Quick Faculty Workflows</h2>
          <div className="space-y-3">
            {[
              { to: '/faculty/questions', title: 'Generate Draft MCQs with AI', desc: 'Create review-ready questions by topic & difficulty', icon: Brain },
              { to: '/faculty/exams', title: 'Launch 60-Question Timed Exam', desc: 'Configure marks, negative marking & auto-reminders', icon: ClipboardList },
              { to: '/faculty/proctoring', title: 'Review Proctoring Events', desc: 'Inspect flagged browser focus or webcam alerts safely', icon: ShieldAlert },
              { to: '/faculty/results', title: 'Publish Results & Notify Students', desc: 'One-click ranking calculation & instant WebSocket alerts', icon: FileCheck2 },
            ].map(({ to, title, desc, icon: Icon }) => (
              <Link
                key={to}
                to={to}
                className="flex items-center justify-between rounded-xl border border-slate-100 p-3.5 hover:border-indigo-200 hover:bg-indigo-50/40 dark:border-slate-800 dark:hover:bg-indigo-950/20 transition"
              >
                <div className="flex items-center gap-3">
                  <div className="rounded-xl bg-indigo-50 p-2 text-indigo-600 dark:bg-indigo-950/60 dark:text-indigo-400">
                    <Icon className="h-4 w-4" />
                  </div>
                  <div>
                    <p className="text-sm font-semibold">{title}</p>
                    <p className="text-xs text-slate-500">{desc}</p>
                  </div>
                </div>
                <ArrowRight className="h-4 w-4 text-slate-400" />
              </Link>
            ))}
          </div>
        </Card>
      </div>
    </div>
  );
}
