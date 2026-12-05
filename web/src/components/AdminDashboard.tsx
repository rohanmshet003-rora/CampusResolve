import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, LogOut, Upload } from 'lucide-react';
import {
  CATEGORY_LABELS,
  DEPARTMENT_LABELS,
  isOverdue48Hours,
} from '../services/businessLogic';
import {
  adminUpdateComplaint,
  fetchAllComplaints,
} from '../services/complaintService';
import {
  Complaint,
  ComplaintStatus,
  Priority,
  UserProfile,
} from '../types';
import { ComplaintDetailModal } from './ComplaintDetailModal';

interface Props {
  user: UserProfile;
  onLogout: () => void;
}

export const AdminDashboard: React.FC<Props> = ({ user, onLogout }) => {
  const [complaints, setComplaints] = useState<Complaint[]>([]);
  const [loading, setLoading] = useState(true);
  const [statusFilter, setStatusFilter] = useState<'ALL' | ComplaintStatus>('ALL');
  const [editing, setEditing] = useState<Complaint | null>(null);
  const [detailTarget, setDetailTarget] = useState<Complaint | null>(null);

  const [newStatus, setNewStatus] = useState<ComplaintStatus>('PENDING');
  const [newPriority, setNewPriority] = useState<Priority>('LOW');
  const [escalated, setEscalated] = useState(false);
  const [remarks, setRemarks] = useState('');
  const [afterImage, setAfterImage] = useState<File | null>(null);
  const [saving, setSaving] = useState(false);

  const loadComplaints = useCallback(async () => {
    setLoading(true);
    try {
      const all = await fetchAllComplaints();
      setComplaints(all);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadComplaints();
  }, [loadComplaints]);

  const openEditor = (c: Complaint) => {
    setEditing(c);
    setNewStatus(c.status);
    setNewPriority(c.priority);
    setEscalated(c.escalated);
    setRemarks(c.adminRemarks);
    setAfterImage(null);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    setSaving(true);
    try {
      await adminUpdateComplaint({
        complaintId: editing.id,
        status: newStatus,
        priority: newPriority,
        escalated,
        adminRemarks: remarks,
        actorName: user.fullName,
        afterImage,
        adminUid: user.uid,
      });
      setEditing(null);
      await loadComplaints();
    } finally {
      setSaving(false);
    }
  };

  const stats = useMemo(() => {
    const total = complaints.length;
    const pending = complaints.filter((c) => c.status === 'PENDING').length;
    const resolved = complaints.filter((c) => c.status === 'RESOLVED').length;
    const overdue = complaints.filter(
      (c) => c.escalated || isOverdue48Hours(c)
    ).length;
    return { total, pending, resolved, overdue };
  }, [complaints]);

  const filtered = useMemo(
    () =>
      statusFilter === 'ALL'
        ? complaints
        : complaints.filter((c) => c.status === statusFilter),
    [complaints, statusFilter]
  );

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-4">
          <div>
            <h1 className="text-xl font-bold text-slate-900">
              CampusResolve Admin
            </h1>
            <p className="text-xs text-slate-500">
              Administrator Portal • {user.fullName}
            </p>
          </div>
          <button
            onClick={onLogout}
            className="flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
          >
            <LogOut className="h-4 w-4" />
            Sign Out
          </button>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-6">
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <div className="rounded-xl border border-slate-200 bg-white p-4">
            <p className="text-xs font-medium text-slate-500">Total Complaints</p>
            <p className="mt-1 text-2xl font-bold text-slate-900">{stats.total}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-4">
            <p className="text-xs font-medium text-amber-600">Pending</p>
            <p className="mt-1 text-2xl font-bold text-amber-600">{stats.pending}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-4">
            <p className="text-xs font-medium text-red-600">Escalated / &gt;48h</p>
            <p className="mt-1 text-2xl font-bold text-red-600">{stats.overdue}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-4">
            <p className="text-xs font-medium text-emerald-600">Resolved</p>
            <p className="mt-1 text-2xl font-bold text-emerald-600">{stats.resolved}</p>
          </div>
        </div>

        <div className="mt-6 flex flex-wrap gap-2">
          {(['ALL', 'PENDING', 'IN_PROGRESS', 'RESOLVED'] as const).map((s) => (
            <button
              key={s}
              onClick={() => setStatusFilter(s)}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold ${
                statusFilter === s
                  ? 'bg-indigo-600 text-white'
                  : 'bg-white text-slate-600 hover:bg-slate-100'
              }`}
            >
              {s.replace('_', ' ')}
            </button>
          ))}
        </div>

        <div className="mt-4 overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold text-slate-600">
              <tr>
                <th className="px-4 py-3">Complaint</th>
                <th className="px-4 py-3">Department</th>
                <th className="px-4 py-3">Priority</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Upvotes</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr>
                  <td colSpan={6} className="px-4 py-6 text-center text-slate-500">
                    Loading complaints...
                  </td>
                </tr>
              ) : filtered.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-4 py-6 text-center text-slate-500">
                    No complaints match this filter.
                  </td>
                </tr>
              ) : (
                filtered.map((c) => {
                  const overdue = isOverdue48Hours(c);
                  return (
                    <tr key={c.id} className="hover:bg-slate-50">
                      <td className="px-4 py-3">
                        <div className="font-semibold text-slate-900">{c.title}</div>
                        <div className="text-xs text-slate-500">
                          {c.studentName} • {CATEGORY_LABELS[c.category]} • {c.location}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-xs text-slate-600">
                        {DEPARTMENT_LABELS[c.department]}
                      </td>
                      <td className="px-4 py-3">
                        <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                          {c.priority}
                        </span>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex items-center gap-1.5">
                          <span className="text-xs font-semibold text-slate-700">
                            {c.status.replace('_', ' ')}
                          </span>
                          {(c.escalated || overdue) && (
                            <AlertTriangle className="h-3.5 w-3.5 text-red-600" />
                          )}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-xs font-semibold text-slate-700">
                        {c.upvoteCount}
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="flex justify-end gap-2">
                          <button
                            onClick={() => setDetailTarget(c)}
                            className="rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-100"
                          >
                            View
                          </button>
                          <button
                            onClick={() => openEditor(c)}
                            className="rounded-lg bg-indigo-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-indigo-700"
                          >
                            Update
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </main>

      {editing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form
            onSubmit={handleSave}
            className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl"
          >
            <h3 className="text-lg font-bold text-slate-900">Update Complaint</h3>
            <p className="mt-1 text-xs text-slate-500">{editing.title}</p>

            <div className="mt-4 space-y-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700">Status</label>
                <select
                  value={newStatus}
                  onChange={(e) => setNewStatus(e.target.value as ComplaintStatus)}
                  className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                >
                  <option value="PENDING">Pending</option>
                  <option value="IN_PROGRESS">In Progress</option>
                  <option value="RESOLVED">Resolved</option>
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700">Priority</label>
                <select
                  value={newPriority}
                  onChange={(e) => setNewPriority(e.target.value as Priority)}
                  className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                >
                  <option value="HIGH">High</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="LOW">Low</option>
                </select>
              </div>

              <label className="flex items-center gap-2 text-xs font-semibold text-slate-700">
                <input
                  type="checkbox"
                  checked={escalated}
                  onChange={(e) => setEscalated(e.target.checked)}
                />
                Mark as Escalated
              </label>

              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Admin Remarks
                </label>
                <textarea
                  rows={3}
                  value={remarks}
                  onChange={(e) => setRemarks(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  After Photo Evidence (Optional)
                </label>
                <label className="mt-1 flex cursor-pointer items-center gap-2 rounded-lg border border-dashed border-slate-300 px-3 py-2 text-xs text-slate-600">
                  <Upload className="h-4 w-4 text-indigo-600" />
                  <span>{afterImage ? afterImage.name : 'Choose an image...'}</span>
                  <input
                    type="file"
                    accept="image/*"
                    className="hidden"
                    onChange={(e) => setAfterImage(e.target.files?.[0] || null)}
                  />
                </label>
              </div>
            </div>

            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditing(null)}
                className="rounded-lg px-4 py-2 text-sm text-slate-600 hover:bg-slate-100"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={saving}
                className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
              >
                {saving ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>
        </div>
      )}

      {detailTarget && (
        <ComplaintDetailModal
          complaint={detailTarget}
          isStudentOwner={false}
          onClose={() => setDetailTarget(null)}
          onUpdated={loadComplaints}
        />
      )}
    </div>
  );
};
