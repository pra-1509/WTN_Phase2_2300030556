import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Users, ClipboardList, CheckCircle2, Clock, Activity, BookOpen, ArrowRight } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import { authApi, examApi, analyticsApi, questionApi } from '../../api/services';
import { Card, PageHeader, StatCard, Badge, Skeleton, Button } from '../../components/UI';

export default function AdminDashboard() {
  const [loading, setLoading] = useState(true);
  const [stats, setStats] = useState(null);
  const [exams, setExams] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [platform, setPlatform] = useState(null);

  useEffect(() => {
    Promise.allSettled([
      authApi.adminStats(),
      examApi.list(),
      questionApi.listSubjects(),
      analyticsApi.platform(),
    ])
      .then(([s, e, sub, p]) => {
        if (s.status === 'fulfilled') setStats(s.value);
        if (e.status === 'fulfilled') setExams(e.value);
        if (sub.status === 'fulfilled') setSubjects(sub.value);
        if (p.status === 'fulfilled') setPlatform(p.value);
      })
      .finally(() => setLoading(false));
  }, []);

  const distData = platform?.scoreDistribution
    ? Object.entries(platform.scoreDistribution).map(([band, count]) => ({ band, count }))
    : [];

  return (
    <div>
      <PageHeader
        title="Administrator Dashboard"
        description="System-wide overview of users, examinations, subjects, and assessment performance."
        actions={
          <Link to="/admin/users">
            <Button>
              Manage Users <ArrowRight className="h-4 w-4" />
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
          <StatCard
            title="Total Students"
            value={stats?.students ?? 0}
            subtitle={`${stats?.pending ?? 0} pending approval`}
            icon={Users}
            color="indigo"
          />
          <StatCard
            title="Faculty Members"
            value={stats?.faculty ?? 0}
            subtitle={`${stats?.admins ?? 0} administrators`}
            icon={Activity}
            color="blue"
          />
          <StatCard
            title="Total Examinations"
            value={exams.length}
            subtitle={`${exams.filter((e) => e.status === 'ACTIVE').length} active now`}
            icon={ClipboardList}
            color="violet"
          />
          <StatCard
            title="Pass Rate"
            value={`${platform?.passRate ?? 0}%`}
            subtitle={`Avg score ${platform?.averagePercentage ?? 0}%`}
            icon={CheckCircle2}
            color="emerald"
          />
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <Card className="p-6 lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold">Platform Score Distribution</h2>
            <Badge variant="indigo">{platform?.totalResults ?? 0} results</Badge>
          </div>
          {distData.length > 0 ? (
            <ResponsiveContainer width="100%" height={260}>
              <BarChart data={distData}>
                <CartesianGrid strokeDasharray="3 3" strokeOpacity={0.2} />
                <XAxis dataKey="band" fontSize={12} />
                <YAxis allowDecimals={false} fontSize={12} />
                <Tooltip />
                <Bar dataKey="count" fill="#4f46e5" radius={[8, 8, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          ) : (
            <div className="flex h-60 items-center justify-center text-sm text-slate-400">
              No result data yet. Results will appear as students complete exams.
            </div>
          )}
        </Card>

        <Card className="p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold">Quick Stats</h2>
            <BookOpen className="h-4 w-4 text-slate-400" />
          </div>
          <div className="space-y-4">
            <div className="flex items-center justify-between rounded-xl bg-slate-50 p-3.5 dark:bg-slate-800/60">
              <span className="text-sm text-slate-600 dark:text-slate-300">Active Accounts</span>
              <Badge variant="emerald">{stats?.active ?? 0}</Badge>
            </div>
            <div className="flex items-center justify-between rounded-xl bg-slate-50 p-3.5 dark:bg-slate-800/60">
              <span className="text-sm text-slate-600 dark:text-slate-300">Pending Approvals</span>
              <Badge variant="amber">{stats?.pending ?? 0}</Badge>
            </div>
            <div className="flex items-center justify-between rounded-xl bg-slate-50 p-3.5 dark:bg-slate-800/60">
              <span className="text-sm text-slate-600 dark:text-slate-300">Suspended Users</span>
              <Badge variant="rose">{stats?.suspended ?? 0}</Badge>
            </div>
            <div className="flex items-center justify-between rounded-xl bg-slate-50 p-3.5 dark:bg-slate-800/60">
              <span className="text-sm text-slate-600 dark:text-slate-300">Registered Subjects</span>
              <Badge variant="blue">{subjects.length}</Badge>
            </div>
          </div>
        </Card>
      </div>

      <Card className="mt-6 p-6">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-base font-semibold">Recent Examinations</h2>
          <Link to="/faculty/exams" className="text-xs font-semibold text-indigo-600 hover:underline dark:text-indigo-400">
            View all
          </Link>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-xs uppercase text-slate-500 dark:border-slate-800">
                <th className="py-3 pr-4">Title</th>
                <th className="py-3 pr-4">Duration</th>
                <th className="py-3 pr-4">Marks</th>
                <th className="py-3 pr-4">Starts</th>
                <th className="py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {exams.slice(0, 6).map((exam) => (
                <tr key={exam.id} className="hover:bg-slate-50 dark:hover:bg-slate-800/40">
                  <td className="py-3 pr-4 font-medium">{exam.title}</td>
                  <td className="py-3 pr-4 text-slate-500">
                    <span className="inline-flex items-center gap-1">
                      <Clock className="h-3.5 w-3.5" /> {exam.durationMinutes} min
                    </span>
                  </td>
                  <td className="py-3 pr-4 text-slate-500">{exam.totalMarks}</td>
                  <td className="py-3 pr-4 text-slate-500">{new Date(exam.startsAt).toLocaleString()}</td>
                  <td className="py-3">
                    <Badge variant={exam.status === 'ACTIVE' ? 'emerald' : 'indigo'}>{exam.status}</Badge>
                  </td>
                </tr>
              ))}
              {exams.length === 0 && (
                <tr>
                  <td colSpan={5} className="py-8 text-center text-slate-400">
                    No examinations scheduled yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
