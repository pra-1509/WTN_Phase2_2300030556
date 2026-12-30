import React, { useState } from 'react';
import { Save, Shield } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { authApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Input, Button, Badge } from '../../components/UI';

export default function ProfilePage() {
  const { user, setUser } = useAuth();
  const toast = useToast();
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [saving, setSaving] = useState(false);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const updated = await authApi.updateProfile({ fullName });
      setUser(updated);
      localStorage.setItem('smartassess_user', JSON.stringify(updated));
      toast.success('Profile updated successfully');
    } catch (err) {
      toast.error(getApiError(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-2xl">
      <PageHeader title="Account Profile" description="Manage your personal information and inspect your platform role." />
      <Card className="p-6 space-y-6">
        <div className="flex items-center gap-4">
          <div className="gradient-brand flex h-16 w-16 items-center justify-center rounded-2xl text-xl font-bold text-white shadow-sm">
            {(user?.fullName || user?.email || 'U').slice(0, 2).toUpperCase()}
          </div>
          <div>
            <h2 className="text-lg font-bold">{user?.fullName}</h2>
            <p className="text-sm text-slate-500">{user?.email}</p>
            <div className="mt-2 flex flex-wrap gap-1.5">
              {user?.roles?.map((r) => (
                <Badge key={r} variant="indigo"><Shield className="h-3 w-3" /> {r}</Badge>
              ))}
              <Badge variant="emerald">{user?.accountStatus}</Badge>
            </div>
          </div>
        </div>

        <form onSubmit={handleSave} className="space-y-4 border-t border-slate-100 pt-5 dark:border-slate-800">
          <Input label="Full Name" required value={fullName} onChange={(e) => setFullName(e.target.value)} />
          <Input label="Email Address" value={user?.email || ''} disabled />
          <div className="flex justify-end">
            <Button type="submit" disabled={saving}>
              <Save className="h-4 w-4" /> {saving ? 'Saving...' : 'Save Changes'}
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
}
