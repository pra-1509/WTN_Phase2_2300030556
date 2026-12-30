import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Sparkles, Trophy, ClipboardList, TrendingUp, Flame, Award, ArrowRight, PlayCircle } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import { useAuth } from '../../context/AuthContext';
import { examApi, resultApi, analyticsApi, questionApi } from '../../api/services';
import { Card, PageHeader, StatCard, Badge, Button, Skeleton } from '../../components/UI';

export default function StudentDashboard() {
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [exams, setExams] = useState([]);
  const [results, setResults] = useState([]);
  const [ai, setAi] = useState(null);
  const [subjects, setSubjects] = useState([]);
  const [perf, setPerf] = useState([]);

  useEffect(() => {
    if (!user?.id) return;
    Promise.allSettled([
      examApi.list(),
      resultApi.myHistory(),
      analyticsApi.studentAiSummary(user.id),
      questionApi.listSubjects(),
      resultApi.studentPerformance(user.id),
    ])
      .then(([e, r, a, s, p]) => {
        if (e.status === 'fulfilled') setExams(e.value);
        if (r.status === 'fulfilled') setResults(r.value);
        if (a.status === 'fulfilled') setAi(a.value);
        if (s.status === 'fulfilled') setSubjects(s.value);
        if (p.status === 'fulfilled') setPerf(p.value);
      })
      .finally(() => setLoading(false));
  }, [user?.id]);

  const subjectChart = perf.map((p) => ({
    subject: subjects.find((s) => s.id === p.subjectId)?.code || String(p.subjectId).slice(0, 6),
    average: Number(p.averagePercentage),
  }));

  const now = Date.now();
  const availableExams = exams.filter((e) => new Date(e.startsAt).getTime() <= now && new Date(e.endsAt).getTime() >= now);
  const upcomingExams = exams.filter((e) => new Date(e.startsAt).getTime() > now);

  return (
    <div>
      <PageHeader
        title={`Welcome, ${user?.fullName?.split(' ')[0] || 'Student'}`}
        description="Track your upcoming exams, AI-powered study recommendations, streaks, and subject mastery."
        actions={
          <Link to="/student/adaptive">
            <Button>
              <Sparkles className="h-4 w-4" /> Adaptive Practice
            </Button>
          </Link>
        }
      />

      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
          {[...Array(4)].map((_, i) => <Skeleton key={i} className="h-28" />)}
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
          <StatCard title="Available Exams" value={availableExams.length} subtitle={`${upcomingExams.length} upcoming`} icon={ClipboardList} color="indigo" />
          <StatCard title="Average Score" value={`${ai?.averagePercentage ?? 0}%`} subtitle={`${results.length} completed`} icon={TrendingUp} color="blue" />
          <StatCard title="Pass Streak" value={`${ai?.passStreak ?? 0}`} subtitle="Consecutive passed exams" icon={Flame} color="amber" />
          <StatCard title="Earned Badges" value={ai?.badges?.length ?? 0} subtitle="Achievements unlocked" icon={Award} color="emerald" />
        </div>
      )}

      {ai && (
        <Card className="mb-6 p-6 border-indigo-200/80 bg-gradient-to-br from-indigo-50/80 via-white to-blue-50/60 dark:border-indigo-900/60 dark:from-indigo-950/40 dark:via-slate-900 dark:to-slate-900">
          <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
            <div className="flex items-center gap-2">
              <div className="gradient-brand rounded-xl p-2 text-white">
                <Sparkles className="h-4 w-4" />
              </div>
              <div>
                <h2 className="text-base font-semibold">AI Performance Analyzer</h2>
                <p className="text-[11px] text-slate-500">Personalized coaching based on your exam history</p>
              </div>
            </div>
            <Badge variant="indigo">{ai.source === 'AI_OPENAI' ? 'OpenAI Insights' : 'Smart Rule-Based Insights'}</Badge>
          </div>
          <p className="text-sm text-slate-700 dark:text-slate-200 leading-relaxed mb-4">{ai.summary}</p>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3 mb-4">
            {ai.recommendations?.map((rec, i) => (
              <div key={i} className="flex items-start gap-2 rounded-xl bg-white/80 p-3 text-xs text-slate-700 border border-indigo-100 dark:bg-slate-800/70 dark:border-slate-700 dark:text-slate-200">
                <ArrowRight className="h-3.5 w-3.5 text-indigo-500 shrink-0 mt-0.5" />
                <span>{rec}</span>
              </div>
            ))}
          </div>
          {ai.badges?.length > 0 && (
            <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-indigo-100 dark:border-slate-800">
              <span className="text-xs font-medium text-slate-500">Badges:</span>
              {ai.badges.map((b) => (
                <Badge key={b} variant="emerald"><Trophy className="h-3 w-3" /> {b}</Badge>
              ))}
            </div>
          )}
        </Card>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card className="p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold">Available & Upcoming Exams</h2>
            <Link to="/student/exams" className="text-xs font-semibold text-indigo-600 hover:underline dark:text-indigo-400">
              View all
            </Link>
          </div>
          <div className="space-y-3">
            {exams.slice(0, 4).map((exam) => {
              const isOpen = new Date(exam.startsAt).getTime() <= now && new Date(exam.endsAt).getTime() >= now;
              return (
                <div key={exam.id} className="flex items-center justify-between gap-3 rounded-xl border border-slate-100 p-3.5 dark:border-slate-800">
                  <div className="min-w-0">
                    <p className="truncate font-semibold text-sm">{exam.title}</p>
                    <p className="text-xs text-slate-500">{exam.durationMinutes} min · {exam.totalMarks} marks</p>
                  </div>
                  {isOpen ? (
                    <Link to={`/exam/${exam.id}`}>
                      <Button size="sm"><PlayCircle className="h-3.5 w-3.5" /> Start</Button>
                    </Link>
                  ) : (
                    <Badge variant="indigo">Scheduled</Badge>
                  )}
                </div>
              );
            })}
            {exams.length === 0 && <p className="py-8 text-center text-sm text-slate-400">No examinations assigned yet.</p>}
          </div>
        </Card>

        <Card className="p-6">
          <h2 className="text-base font-semibold mb-4">Subject-Wise Performance</h2>
          {subjectChart.length > 0 ? (
            <ResponsiveContainer width="100%" height={240}>
              <BarChart data={subjectChart}>
                <CartesianGrid strokeDasharray="3 3" strokeOpacity={0.2} />
                <XAxis dataKey="subject" fontSize={12} />
                <YAxis domain={[0, 100]} fontSize={12} />
                <Tooltip />
                <Bar dataKey="average" fill="#2563eb" radius={[8, 8, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          ) : (
            <div className="flex h-60 items-center justify-center text-sm text-slate-400">
              Complete exams to see your subject mastery chart.
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
