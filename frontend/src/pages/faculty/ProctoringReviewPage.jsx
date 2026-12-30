import React, { useEffect, useState } from 'react';
import { ShieldAlert, CheckCircle2, XCircle, Eye } from 'lucide-react';
import { examApi, assessmentApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Select, Badge, Button, EmptyState } from '../../components/UI';

export default function ProctoringReviewPage() {
  const toast = useToast();
  const [exams, setExams] = useState([]);
  const [examId, setExamId] = useState('');
  const [events, setEvents] = useState([]);

  useEffect(() => {
    examApi.list().then((list) => {
      setExams(list);
      if (list.length) setExamId(list[0].id);
    });
  }, []);

  useEffect(() => {
    if (!examId) return;
    assessmentApi
      .listProctorEventsByExam(examId)
      .then(setEvents)
      .catch((err) => toast.error(getApiError(err)));
  }, [examId]);

  const review = async (eventId, status) => {
    try {
      const updated = await assessmentApi.reviewProctorEvent(eventId, status);
      setEvents((prev) => prev.map((e) => (e.id === eventId ? updated : e)));
      toast.success(`Event marked as ${status}`);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  return (
    <div>
      <PageHeader
        title="Proctoring Review Center"
        description="Privacy-conscious review log. Events are strictly review flags — never automatic misconduct verdicts."
      />

      <Card className="mb-5 p-4 flex flex-col sm:flex-row sm:items-center gap-4">
        <div className="sm:w-80">
          <Select label="Filter by Examination" value={examId} onChange={(e) => setExamId(e.target.value)}>
            {exams.map((e) => <option key={e.id} value={e.id}>{e.title}</option>)}
          </Select>
        </div>
        <div className="rounded-xl bg-amber-50 px-4 py-2.5 text-xs text-amber-800 dark:bg-amber-950/50 dark:text-amber-200">
          Human judgment required: review timestamps and context before taking any academic action.
        </div>
      </Card>

      {events.length === 0 ? (
        <EmptyState icon={ShieldAlert} title="No proctoring events logged" description="Flagged browser focus or webcam events for the selected exam will appear here." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/60">
                <tr className="text-xs uppercase text-slate-500">
                  <th className="px-5 py-3.5">Event Type</th>
                  <th className="px-5 py-3.5">Severity</th>
                  <th className="px-5 py-3.5">Timestamp</th>
                  <th className="px-5 py-3.5">Review Status</th>
                  <th className="px-5 py-3.5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {events.map((ev) => (
                  <tr key={ev.id}>
                    <td className="px-5 py-3.5">
                      <p className="font-medium">{ev.eventType}</p>
                      <p className="text-xs text-slate-500">{ev.details || 'Recorded during active attempt'}</p>
                    </td>
                    <td className="px-5 py-3.5">
                      <Badge variant={ev.severity === 'HIGH' ? 'rose' : ev.severity === 'MEDIUM' ? 'amber' : 'slate'}>
                        {ev.severity}
                      </Badge>
                    </td>
                    <td className="px-5 py-3.5 text-xs text-slate-500">{new Date(ev.occurredAt).toLocaleString()}</td>
                    <td className="px-5 py-3.5">
                      <Badge variant={ev.reviewStatus === 'PENDING_REVIEW' ? 'amber' : ev.reviewStatus === 'DISMISSED' ? 'emerald' : 'indigo'}>
                        {ev.reviewStatus}
                      </Badge>
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="flex justify-end gap-2">
                        <Button size="sm" variant="outline" onClick={() => review(ev.id, 'REVIEWED')}>
                          <Eye className="h-3.5 w-3.5" /> Mark Reviewed
                        </Button>
                        <Button size="sm" variant="outline" onClick={() => review(ev.id, 'DISMISSED')}>
                          <XCircle className="h-3.5 w-3.5 text-emerald-500" /> Dismiss
                        </Button>
                      </div>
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
