import React, { useEffect, useState } from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid, PieChart, Pie, Cell } from 'recharts';
import { CheckCircle2, XCircle, TrendingUp, Mail, Send } from 'lucide-react';
import { analyticsApi, notificationApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, StatCard, Badge, Button } from '../../components/UI';

const COLORS = ['#10b981', '#f43f5e'];

export default function AdminAnalyticsPage() {
  const toast = useToast();
  const [platform, setPlatform] = useState(null);
  const [emailLogs, setEmailLogs] = useState([]);

  useEffect(() => {
    analyticsApi.platform().then(setPlatform).catch((err) => toast.error(getApiError(err)));
    notificationApi.emailLogs().then(setEmailLogs).catch(() => {});
  }, []);

  const triggerReminders = async () => {
    try {
      const res = await notificationApi.dispatchReminders();
      toast.success(`Reminders processed: ${res.processed}, sent: ${res.sent}, failed: ${res.failed}`);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const distData = platform?.scoreDistribution
    ? Object.entries(platform.scoreDistribution).map(([band, count]) => ({ band, count }))
    : [];

  const passFail = [
    { name: 'Passed', value: platform?.passedCount ?? 0 },
    { name: 'Failed', value: platform?.failedCount ?? 0 },
  ];

  return (
    <div>
      <PageHeader
        title="Platform Analytics & Delivery"
        description="Monitor assessment outcomes, score distributions, and notification email delivery logs."
        actions={
          <Button variant="outline" onClick={triggerReminders}>
            <Send className="h-4 w-4" /> Dispatch Due Reminders
          </Button>
        }
      />

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-6">
        <StatCard title="Average Score" value={`${platform?.averagePercentage ?? 0}%`} icon={TrendingUp} color="indigo" />
        <StatCard title="Passed Results" value={platform?.passedCount ?? 0} subtitle={`${platform?.passRate ?? 0}% pass rate`} icon={CheckCircle2} color="emerald" />
        <StatCard title="Failed Results" value={platform?.failedCount ?? 0} icon={XCircle} color="rose" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
        <Card className="p-6">
          <h2 className="text-base font-semibold mb-4">Score Distribution</h2>
          <ResponsiveContainer width="100%" height={260}>
            <BarChart data={distData}>
              <CartesianGrid strokeDasharray="3 3" strokeOpacity={0.2} />
              <XAxis dataKey="band" fontSize={12} />
              <YAxis allowDecimals={false} fontSize={12} />
              <Tooltip />
              <Bar dataKey="count" fill="#2563eb" radius={[8, 8, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </Card>

        <Card className="p-6">
          <h2 className="text-base font-semibold mb-4">Pass vs Fail Ratio</h2>
          <ResponsiveContainer width="100%" height={260}>
            <PieChart>
              <Pie data={passFail} dataKey="value" nameKey="name" innerRadius={65} outerRadius={100} paddingAngle={4}>
                {passFail.map((_, idx) => <Cell key={idx} fill={COLORS[idx]} />)}
              </Pie>
              <Tooltip />
            </PieChart>
          </ResponsiveContainer>
        </Card>
      </div>

      <Card className="p-6">
        <div className="mb-4 flex items-center gap-2">
          <Mail className="h-4 w-4 text-indigo-500" />
          <h2 className="text-base font-semibold">Recent Email Delivery Logs</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-xs uppercase text-slate-500 dark:border-slate-800">
                <th className="py-2.5 pr-4">Recipient</th>
                <th className="py-2.5 pr-4">Subject</th>
                <th className="py-2.5 pr-4">Status</th>
                <th className="py-2.5">Details</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {emailLogs.slice(0, 15).map((entry) => (
                <tr key={entry.id}>
                  <td className="py-2.5 pr-4 font-medium">{entry.recipientEmail}</td>
                  <td className="py-2.5 pr-4 text-slate-500">{entry.subject}</td>
                  <td className="py-2.5 pr-4">
                    <Badge variant={entry.status === 'SENT' ? 'emerald' : entry.status === 'SKIPPED' ? 'amber' : 'rose'}>
                      {entry.status}
                    </Badge>
                  </td>
                  <td className="py-2.5 text-xs text-slate-400 max-w-xs truncate">{entry.errorMessage || 'Delivered'}</td>
                </tr>
              ))}
              {emailLogs.length === 0 && (
                <tr>
                  <td colSpan={4} className="py-6 text-center text-slate-400">No email logs recorded yet.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
