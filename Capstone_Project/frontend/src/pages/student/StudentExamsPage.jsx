import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, Clock, Calendar, PlayCircle, CheckCircle2 } from 'lucide-react';
import { examApi } from '../../api/services';
import { Card, PageHeader, Badge, Button, EmptyState } from '../../components/UI';

export default function StudentExamsPage() {
  const [exams, setExams] = useState([]);
  const [attempts, setAttempts] = useState([]);

  useEffect(() => {
    Promise.allSettled([examApi.list(), examApi.myAttempts()]).then(([e, a]) => {
      if (e.status === 'fulfilled') setExams(e.value);
      if (a.status === 'fulfilled') setAttempts(a.value);
    });
  }, []);

  const attemptFor = (examId) => attempts.find((a) => a.examId === examId);
  const now = Date.now();

  return (
    <div>
      <PageHeader
        title="My Examinations"
        description="Start available examinations, resume active attempts, or review scheduled assessments."
      />

      {exams.length === 0 ? (
        <EmptyState icon={ClipboardList} title="No examinations available" description="Assigned examinations will appear here once scheduled by faculty." />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {exams.map((exam) => {
            const attempt = attemptFor(exam.id);
            const isOpen = new Date(exam.startsAt).getTime() <= now && new Date(exam.endsAt).getTime() >= now;
            const submitted = attempt?.status === 'SUBMITTED' || attempt?.status === 'EXPIRED';
            return (
              <Card key={exam.id} className="p-5 flex flex-col justify-between gap-4 hover:shadow-md transition">
                <div className="space-y-2">
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="text-base font-semibold">{exam.title}</h3>
                    {submitted ? (
                      <Badge variant="emerald"><CheckCircle2 className="h-3 w-3" /> Submitted</Badge>
                    ) : attempt?.status === 'IN_PROGRESS' ? (
                      <Badge variant="amber">In Progress</Badge>
                    ) : isOpen ? (
                      <Badge variant="emerald">Available</Badge>
                    ) : (
                      <Badge variant="indigo">Upcoming</Badge>
                    )}
                  </div>
                  {exam.description && <p className="text-xs text-slate-500">{exam.description}</p>}
                  <div className="flex flex-wrap gap-3 text-xs text-slate-500 pt-1">
                    <span className="inline-flex items-center gap-1"><Clock className="h-3.5 w-3.5" /> {exam.durationMinutes} min</span>
                    <span className="inline-flex items-center gap-1"><ClipboardList className="h-3.5 w-3.5" /> {exam.questions?.length ?? 0} questions</span>
                    <span className="inline-flex items-center gap-1"><Calendar className="h-3.5 w-3.5" /> {new Date(exam.startsAt).toLocaleString()}</span>
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    <Badge variant="slate">{exam.totalMarks} marks</Badge>
                    <Badge variant="slate">Pass: {exam.passingMarks}</Badge>
                    {exam.negativeMarking && <Badge variant="amber">Negative: -{exam.negativeMarks}</Badge>}
                  </div>
                </div>
                <div className="flex justify-end">
                  {submitted ? (
                    <Link to="/student/results"><Button variant="outline" size="sm">View Results</Button></Link>
                  ) : isOpen ? (
                    <Link to={`/exam/${exam.id}`}>
                      <Button size="sm">
                        <PlayCircle className="h-4 w-4" />
                        {attempt?.status === 'IN_PROGRESS' ? 'Resume Exam' : 'Start Exam'}
                      </Button>
                    </Link>
                  ) : (
                    <Button size="sm" variant="secondary" disabled>Not Open Yet</Button>
                  )}
                </div>
              </Card>
            );
          })}
        </div>
      )}
    </div>
  );
}
