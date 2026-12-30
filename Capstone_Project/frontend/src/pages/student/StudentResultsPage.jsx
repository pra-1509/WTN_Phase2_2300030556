import React, { useEffect, useState } from 'react';
import { Download, FileCheck2, Trophy } from 'lucide-react';
import { resultApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Badge, Button, EmptyState } from '../../components/UI';

export default function StudentResultsPage() {
  const toast = useToast();
  const [results, setResults] = useState([]);

  useEffect(() => {
    resultApi.myHistory().then(setResults).catch((err) => toast.error(getApiError(err)));
  }, []);

  const download = async (resultId) => {
    try {
      await resultApi.downloadPdf(resultId);
      toast.success('PDF report downloaded');
    } catch (err) {
      toast.error(getApiError(err, 'Unable to download PDF report'));
    }
  };

  return (
    <div>
      <PageHeader
        title="Results & PDF Reports"
        description="Inspect your published examination history, rankings, and download official PDF scorecards."
      />

      {results.length === 0 ? (
        <EmptyState icon={FileCheck2} title="No published results yet" description="Your results will appear here once faculty publishes them." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/60">
                <tr className="text-xs uppercase text-slate-500">
                  <th className="px-5 py-3.5">Exam ID</th>
                  <th className="px-5 py-3.5">Marks</th>
                  <th className="px-5 py-3.5">Percentage</th>
                  <th className="px-5 py-3.5">Rank</th>
                  <th className="px-5 py-3.5">Status</th>
                  <th className="px-5 py-3.5 text-right">PDF Report</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {results.map((r) => (
                  <tr key={r.id}>
                    <td className="px-5 py-3.5 font-mono text-xs">{String(r.examId).slice(0, 12)}...</td>
                    <td className="px-5 py-3.5 font-medium">{r.obtainedMarks} / {r.totalMarks}</td>
                    <td className="px-5 py-3.5 font-bold text-indigo-600 dark:text-indigo-400">{r.percentage}%</td>
                    <td className="px-5 py-3.5">
                      {r.rankPosition ? (
                        <Badge variant="amber"><Trophy className="h-3 w-3" /> #{r.rankPosition}</Badge>
                      ) : '—'}
                    </td>
                    <td className="px-5 py-3.5">
                      <Badge variant={r.status === 'PASS' ? 'emerald' : 'rose'}>{r.status}</Badge>
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <Button size="sm" variant="outline" onClick={() => download(r.id)}>
                        <Download className="h-3.5 w-3.5" /> PDF
                      </Button>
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
