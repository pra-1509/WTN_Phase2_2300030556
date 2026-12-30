import React, { useEffect, useState } from 'react';
import { Trophy, Flame, TrendingUp, Award } from 'lucide-react';
import { analyticsApi, questionApi } from '../../api/services';
import { Card, PageHeader, Select, Badge, EmptyState } from '../../components/UI';

export default function LeaderboardPage() {
  const [subjects, setSubjects] = useState([]);
  const [subjectId, setSubjectId] = useState('');
  const [rows, setRows] = useState([]);

  useEffect(() => {
    questionApi.listSubjects().then(setSubjects).catch(() => {});
  }, []);

  useEffect(() => {
    analyticsApi.leaderboard(subjectId || undefined).then(setRows).catch(() => {});
  }, [subjectId]);

  return (
    <div>
      <PageHeader
        title="Smart Leaderboard & Gamification"
        description="Celebrating top scores, consistent pass streaks, and measurable improvement over time."
      />

      <Card className="mb-5 p-4 sm:w-80">
        <Select label="Filter by Subject" value={subjectId} onChange={(e) => setSubjectId(e.target.value)}>
          <option value="">All Subjects (Overall)</option>
          {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
        </Select>
      </Card>

      {rows.length === 0 ? (
        <EmptyState icon={Trophy} title="Leaderboard is warming up" description="Published exam results will populate class rankings and achievement badges." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/60">
                <tr className="text-xs uppercase text-slate-500">
                  <th className="px-5 py-3.5">Rank</th>
                  <th className="px-5 py-3.5">Student</th>
                  <th className="px-5 py-3.5">Exams</th>
                  <th className="px-5 py-3.5">Avg Score</th>
                  <th className="px-5 py-3.5">Streak</th>
                  <th className="px-5 py-3.5">Improvement</th>
                  <th className="px-5 py-3.5">Badges</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {rows.map((row) => (
                  <tr key={row.studentId} className="hover:bg-slate-50 dark:hover:bg-slate-800/40">
                    <td className="px-5 py-3.5 font-bold">
                      {row.rank <= 3 ? (
                        <Badge variant={row.rank === 1 ? 'amber' : row.rank === 2 ? 'slate' : 'indigo'}>
                          <Trophy className="h-3 w-3" /> #{row.rank}
                        </Badge>
                      ) : `#${row.rank}`}
                    </td>
                    <td className="px-5 py-3.5 font-mono text-xs">{String(row.studentId).slice(0, 12)}...</td>
                    <td className="px-5 py-3.5">{row.examsCompleted}</td>
                    <td className="px-5 py-3.5 font-semibold text-indigo-600 dark:text-indigo-400">{row.averagePercentage}%</td>
                    <td className="px-5 py-3.5">
                      <span className="inline-flex items-center gap-1 text-amber-600 font-medium">
                        <Flame className="h-3.5 w-3.5" /> {row.passStreak}
                      </span>
                    </td>
                    <td className="px-5 py-3.5">
                      <span className={`inline-flex items-center gap-1 font-medium ${Number(row.improvementDelta) >= 0 ? 'text-emerald-600' : 'text-rose-600'}`}>
                        <TrendingUp className="h-3.5 w-3.5" /> {Number(row.improvementDelta) >= 0 ? '+' : ''}{row.improvementDelta}%
                      </span>
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="flex flex-wrap gap-1">
                        {row.badges?.map((b) => (
                          <Badge key={b} variant="emerald"><Award className="h-3 w-3" /> {b}</Badge>
                        ))}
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
