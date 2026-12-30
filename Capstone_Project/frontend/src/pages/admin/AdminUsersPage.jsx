import React, { useEffect, useState } from 'react';
import { Search, Shield, CheckCircle2, Ban, Users } from 'lucide-react';
import { authApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Badge, Button, Skeleton, EmptyState } from '../../components/UI';

export default function AdminUsersPage() {
  const toast = useToast();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');

  const load = () => {
    setLoading(true);
    authApi
      .adminListUsers()
      .then(setUsers)
      .catch((err) => toast.error(getApiError(err)))
      .finally(() => setLoading(false));
  };

  useEffect(load, []);

  const updateStatus = async (id, status) => {
    try {
      const updated = await authApi.updateUserStatus(id, status);
      setUsers((prev) => prev.map((u) => (u.id === id ? updated : u)));
      toast.success(`Account status updated to ${status}`);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const toggleRole = async (user, role) => {
    const current = new Set(user.roles || []);
    if (current.has(role) && current.size === 1) {
      toast.error('A user must have at least one role.');
      return;
    }
    if (current.has(role)) current.delete(role);
    else current.add(role);
    try {
      const updated = await authApi.updateUserRoles(user.id, Array.from(current));
      setUsers((prev) => prev.map((u) => (u.id === user.id ? updated : u)));
      toast.success(`Updated roles for ${user.fullName}`);
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const filtered = users.filter((u) => {
    const matchesSearch =
      u.fullName?.toLowerCase().includes(search.toLowerCase()) ||
      u.email?.toLowerCase().includes(search.toLowerCase());
    const matchesStatus = statusFilter === 'ALL' || u.accountStatus === statusFilter;
    return matchesSearch && matchesStatus;
  });

  return (
    <div>
      <PageHeader
        title="Users & Role Management"
        description="Approve pending registrations, suspend accounts, and manage student, faculty, and admin roles."
      />

      <Card className="mb-5 p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="absolute left-3.5 top-2.5 h-4 w-4 text-slate-400" />
          <input
            placeholder="Search by name or email..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full rounded-xl border border-slate-300 bg-white pl-10 pr-4 py-2 text-sm focus:border-indigo-500 focus:outline-none dark:border-slate-700 dark:bg-slate-950"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
        >
          <option value="ALL">All Statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="PENDING">Pending</option>
          <option value="SUSPENDED">Suspended</option>
        </select>
      </Card>

      {loading ? (
        <div className="space-y-3">{[...Array(5)].map((_, i) => <Skeleton key={i} className="h-16" />)}</div>
      ) : filtered.length === 0 ? (
        <EmptyState icon={Users} title="No matching users" description="Adjust your search query or status filter." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 dark:bg-slate-800/60">
                <tr className="text-xs uppercase text-slate-500">
                  <th className="px-5 py-3.5">User</th>
                  <th className="px-5 py-3.5">Status</th>
                  <th className="px-5 py-3.5">Roles (click to toggle)</th>
                  <th className="px-5 py-3.5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {filtered.map((user) => (
                  <tr key={user.id} className="hover:bg-slate-50 dark:hover:bg-slate-800/40">
                    <td className="px-5 py-3.5">
                      <p className="font-semibold">{user.fullName}</p>
                      <p className="text-xs text-slate-500">{user.email}</p>
                    </td>
                    <td className="px-5 py-3.5">
                      <Badge
                        variant={
                          user.accountStatus === 'ACTIVE'
                            ? 'emerald'
                            : user.accountStatus === 'PENDING'
                            ? 'amber'
                            : 'rose'
                        }
                      >
                        {user.accountStatus}
                      </Badge>
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="flex flex-wrap gap-1.5">
                        {['STUDENT', 'FACULTY', 'ADMIN'].map((role) => {
                          const active = user.roles?.includes(role);
                          return (
                            <button
                              key={role}
                              onClick={() => toggleRole(user, role)}
                              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-medium border transition cursor-pointer ${
                                active
                                  ? 'border-indigo-500 bg-indigo-50 text-indigo-700 dark:bg-indigo-950/60 dark:text-indigo-300'
                                  : 'border-slate-200 text-slate-400 hover:border-slate-300 dark:border-slate-700'
                              }`}
                            >
                              <Shield className="h-3 w-3" /> {role}
                            </button>
                          );
                        })}
                      </div>
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="flex justify-end gap-2">
                        {user.accountStatus !== 'ACTIVE' && (
                          <Button size="sm" variant="outline" onClick={() => updateStatus(user.id, 'ACTIVE')}>
                            <CheckCircle2 className="h-3.5 w-3.5 text-emerald-500" /> Activate
                          </Button>
                        )}
                        {user.accountStatus !== 'SUSPENDED' && (
                          <Button size="sm" variant="outline" onClick={() => updateStatus(user.id, 'SUSPENDED')}>
                            <Ban className="h-3.5 w-3.5 text-rose-500" /> Suspend
                          </Button>
                        )}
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
