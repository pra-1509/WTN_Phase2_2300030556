import React, { useEffect, useState } from 'react';
import { Bell, CheckCheck, Trash2, Settings, Send, Megaphone } from 'lucide-react';
import { useNotifications } from '../../context/NotificationContext';
import { useAuth } from '../../context/AuthContext';
import { notificationApi, authApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Button, Badge, Modal, Input, Textarea, EmptyState } from '../../components/UI';

export default function NotificationsPage() {
  const { notifications, unreadCount, markRead, markAllRead, remove, wsConnected } = useNotifications();
  const { hasRole } = useAuth();
  const toast = useToast();
  const [filter, setFilter] = useState('ALL');
  const [prefModal, setPrefModal] = useState(false);
  const [announceModal, setAnnounceModal] = useState(false);
  const [prefs, setPrefs] = useState({
    emailEnabled: true,
    inAppEnabled: true,
    websocketEnabled: true,
    examRemindersEnabled: true,
    resultAlertsEnabled: true,
    reminderMinutesBefore: 30,
  });
  const [announce, setAnnounce] = useState({ title: '', message: '', sendEmail: false });

  useEffect(() => {
    notificationApi.getPreferences().then(setPrefs).catch(() => {});
  }, []);

  const savePrefs = async (e) => {
    e.preventDefault();
    try {
      await notificationApi.updatePreferences({ ...prefs, reminderMinutesBefore: Number(prefs.reminderMinutesBefore) });
      toast.success('Notification preferences updated');
      setPrefModal(false);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const sendAnnouncement = async (e) => {
    e.preventDefault();
    try {
      const users = await authApi.directory();
      const recipients = users.filter((u) => u.roles?.includes('STUDENT')).map((u) => ({ userId: u.id, email: u.email }));
      if (!recipients.length) {
        toast.error('No student recipients found.');
        return;
      }
      await notificationApi.announce({ ...announce, recipients });
      toast.success(`Announcement broadcast to ${recipients.length} students!`);
      setAnnounce({ title: '', message: '', sendEmail: false });
      setAnnounceModal(false);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const visible = filter === 'UNREAD' ? notifications.filter((n) => !n.read) : notifications;

  return (
    <div>
      <PageHeader
        title="Notifications Center"
        description={`Real-time alerts via WebSocket (${wsConnected ? 'connected' : 'reconnecting'}), in-app feed, and email.`}
        actions={
          <>
            {(hasRole('ADMIN') || hasRole('FACULTY')) && (
              <Button variant="outline" onClick={() => setAnnounceModal(true)}>
                <Megaphone className="h-4 w-4" /> Broadcast
              </Button>
            )}
            <Button variant="outline" onClick={() => setPrefModal(true)}>
              <Settings className="h-4 w-4" /> Preferences
            </Button>
            <Button onClick={markAllRead} disabled={unreadCount === 0}>
              <CheckCheck className="h-4 w-4" /> Mark All Read
            </Button>
          </>
        }
      />

      <div className="mb-4 flex gap-2">
        {['ALL', 'UNREAD'].map((tab) => (
          <button
            key={tab}
            onClick={() => setFilter(tab)}
            className={`rounded-xl px-4 py-2 text-xs font-semibold transition cursor-pointer ${
              filter === tab
                ? 'gradient-brand text-white'
                : 'bg-white border border-slate-200 text-slate-600 dark:bg-slate-900 dark:border-slate-800 dark:text-slate-300'
            }`}
          >
            {tab === 'ALL' ? `All (${notifications.length})` : `Unread (${unreadCount})`}
          </button>
        ))}
      </div>

      {visible.length === 0 ? (
        <EmptyState icon={Bell} title="You're all caught up!" description="Exam schedules, reminders, and result publication alerts appear here instantly." />
      ) : (
        <div className="space-y-3">
          {visible.map((n) => (
            <Card key={n.id} className={`p-5 transition ${!n.read ? 'border-indigo-300 bg-indigo-50/40 dark:border-indigo-800 dark:bg-indigo-950/20' : ''}`}>
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-1.5 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge variant={n.type === 'RESULT_PUBLISHED' ? 'emerald' : n.type === 'EXAM_REMINDER' ? 'amber' : 'indigo'}>
                      {n.type}
                    </Badge>
                    {!n.read && <span className="h-2 w-2 rounded-full bg-indigo-600" />}
                    <span className="text-[11px] text-slate-400">{new Date(n.createdAt).toLocaleString()}</span>
                  </div>
                  <h3 className="text-sm font-semibold">{n.title}</h3>
                  <p className="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">{n.message}</p>
                </div>
                <div className="flex gap-1.5">
                  {!n.read && (
                    <Button size="sm" variant="outline" onClick={() => markRead(n.id)}>Read</Button>
                  )}
                  <button onClick={() => remove(n.id)} className="rounded-lg p-2 text-slate-400 hover:bg-rose-50 hover:text-rose-600">
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal open={prefModal} onClose={() => setPrefModal(false)} title="Notification Preferences" maxWidth="max-w-md">
        <form onSubmit={savePrefs} className="space-y-3 text-sm">
          {[
            ['inAppEnabled', 'In-app notifications'],
            ['websocketEnabled', 'Real-time WebSocket popups'],
            ['emailEnabled', 'Email delivery'],
            ['examRemindersEnabled', 'Exam reminder alerts'],
            ['resultAlertsEnabled', 'Result publication alerts'],
          ].map(([key, label]) => (
            <label key={key} className="flex items-center justify-between rounded-xl border border-slate-200 px-3.5 py-2.5 dark:border-slate-800">
              <span>{label}</span>
              <input type="checkbox" checked={Boolean(prefs[key])} onChange={(e) => setPrefs({ ...prefs, [key]: e.target.checked })} className="h-4 w-4 accent-indigo-600" />
            </label>
          ))}
          <Input label="Default reminder lead time (minutes)" type="number" min="5" max="1440" value={prefs.reminderMinutesBefore} onChange={(e) => setPrefs({ ...prefs, reminderMinutesBefore: e.target.value })} />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setPrefModal(false)}>Cancel</Button>
            <Button type="submit">Save Preferences</Button>
          </div>
        </form>
      </Modal>

      <Modal open={announceModal} onClose={() => setAnnounceModal(false)} title="Broadcast Announcement to Students" maxWidth="max-w-lg">
        <form onSubmit={sendAnnouncement} className="space-y-4">
          <Input label="Title" required value={announce.title} onChange={(e) => setAnnounce({ ...announce, title: e.target.value })} />
          <Textarea label="Message" required rows={4} value={announce.message} onChange={(e) => setAnnounce({ ...announce, message: e.target.value })} />
          <label className="flex items-center gap-2 text-xs font-medium">
            <input type="checkbox" checked={announce.sendEmail} onChange={(e) => setAnnounce({ ...announce, sendEmail: e.target.checked })} className="accent-indigo-600" />
            Also deliver via email (when SMTP is configured)
          </label>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setAnnounceModal(false)}>Cancel</Button>
            <Button type="submit"><Send className="h-4 w-4" /> Send Broadcast</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
