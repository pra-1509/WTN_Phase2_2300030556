import React, { useEffect, useState } from 'react';
import { Send, FileCheck2, AlertTriangle, TrendingUp } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import { examApi, resultApi, analyticsApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Select, Button, Badge, StatCard, EmptyState } from '../../components/UI';

export default function FacultyResultsPage() {
  const toast = useToast();
  const [exams, setExams] = useState([]);
  const [examId, setExamId] = useState('');
  const [results, setResults] = useState([]);
  const [analytics, setAnalytics] = useState(null);

  const loadExamData = (id) => {
    if (!id) return;
    Promise.allSettled([resultApi.examResults(id), analyticsApi.exam(id)]).then(([r, a]) => {
      if (r.status === 'fulfilled') setResults(r.value);
      if (a.status === 'fulfilled') setAnalytics(a.value);
    });
  };

  useEffect(() => {
    examApi.list().then((list) => {
      setExams(list);
      if (list.length) {
        setExamId(list[0].id);
        loadExamData(list[0].id);
      }
    });
  }, []);

  const handlePublishAll = async () => {
    try {
      const published = await resultApi.publishAllForExam(examId);
      setResults(published);
      toast.success(`Published ${published.length} results and sent real-time notifications!`);
      loadExamData(examId);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const handlePublishOne = async (resultId) => {
    try {
      await resultApi.publish(resultId);
      toast.success('Result published & student notified!');
      loadExamData(examId);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const distData = analytics?.scoreDistribution
    ? Object.entries(analytics.scoreDistribution).map(([band, count]) => ({ band, count }))
    : [];

  return (
    <div>
      <PageHeader
        title="Results, Rankings & Class Analytics"
        description="Review generated results, publish rankings, and notify students in real time."
        actions={
          <Button onClick={handlePublishAll} disabled={!examId || results.length === 0}>
            <Send className="h-4 w-4" /> Publish All & Notify
          </Button>
        }
      />

      <Card className="mb-5 p-4 sm:w-96">
        <Select
          label="Select Examination"
          value={examId}
          onChange={(e) => {
            setExamId(e.target.value);
            loadExamData(e.target.value);
          }}
        >
          {exams.map((e) => <option key={e.id} value={e.id}>{e.title}</option>)}
        </Select>
      </Card>

      {analytics && (
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-6">
          <StatCard title="Class Average" value={`${analytics.averagePercentage}%`} icon={TrendingUp} color="indigo" />
          <StatCard title="Passed / Total" value={`${analytics.passedCount} / ${analytics.totalSubmissions}`} icon={FileCheck2} color="emerald" />
          <StatCard title="Needs Improvement" value={analytics.studentsNeedingImprovement?.length ?? 0} subtitle="Scored below 50%" icon={AlertTriangle} color="amber" />
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
        <Card className="p-6 lg:col-span-2">
          <h2 className="text-base font-semibold mb-4">Score Distribution</h2>
          <ResponsiveContainer width="100%" height={240}>
            <BarChart data={distData}>
              <CartesianGrid strokeDasharray="3 3" strokeOpacity={0.2} />
              <XAxis dataKey="band" fontSize={12} />
              <YAxis allowDecimals={false} fontSize={12} />
              <Tooltip />
              <Bar dataKey="count" fill="#4f46e5" radius={[8, 8, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </Card>

        <Card className="p-6">
          <h2 className="text-base font-semibold mb-4">Students Needing Support</h2>
          <div className="space-y-2.5">
            {(analytics?.studentsNeedingImprovement || []).map((s) => (
              <div key={s.studentId} className="flex items-center justify-between rounded-xl bg-amber-50 p-3 text-xs dark:bg-amber-950/30">
                <span className="font-mono text-[11px]">{String(s.studentId).slice(0, 8)}...</span>
                <Badge variant="rose">{s.percentage}%</Badge>
              </div>
            ))}
            {(!analytics?.studentsNeedingImprovement || analytics.studentsNeedingImprovement.length === 0) && (
              <p className="text-xs text-slate-400 py-8 text-center">No at-risk students flagged.</p>
            )}
          </div>
        </Card>
      </div>

      {results.length === 0 ? (
        <EmptyState icon={FileCheck2} title="No results generated yet" description="Results appear here after exam submissions are evaluated." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/60">
                <tr className="text-xs uppercase text-slate-500">
                  <th className="px-5 py-3.5">Rank</th>
                  <th className="px-5 py-3.5">Student ID</th>
                  <th className="px-5 py-3.5">Score</th>
                  <th className="px-5 py-3.5">Percentage</th>
                  <th className="px-5 py-3.5">Status</th>
                  <th className="px-5 py-3.5 text-right">Publish</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {results.map((r) => (
                  <tr key={r.id}>
                    <td className="px-5 py-3.5 font-bold">{r.rankPosition ? `#${r.rankPosition}` : '—'}</td>
                    <td className="px-5 py-3.5 font-mono text-xs">{String(r.studentId).slice(0, 13)}...</td>
                    <td className="px-5 py-3.5">{r.obtainedMarks} / {r.totalMarks}</td>
                    <td className="px-5 py-3.5 font-semibold">{r.percentage}%</td>
                    <td className="px-5 py-3.5">
                      <Badge variant={r.status === 'PASS' ? 'emerald' : 'rose'}>{r.status}</Badge>
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      {r.published ? (
                        <Badge variant="indigo">Published</Badge>
                      ) : (
                        <Button size="sm" onClick={() => handlePublishOne(r.id)}>Publish</Button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}
    </div>
  );
}
