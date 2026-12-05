import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, LayoutDashboard, ListChecks, LogOut, Menu, Upload, X } from 'lucide-react';
import { AnalyticsCharts } from './AnalyticsCharts';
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
  const [tab, setTab] = useState<'overview' | 'manage'>('overview');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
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
    <div className="flex min-h-screen flex-col overflow-x-hidden bg-[#F6F8FC] md:flex-row">
      {/* Mobile Top Header */}
      <header className="flex items-center justify-between border-b border-[#E2E8F0] bg-white px-4 py-3 md:hidden">
        <div>
          <h1 className="text-lg font-bold text-[#4F46E5]">CampusResolve</h1>
          <p className="text-[11px] text-[#64748B]">Administrator Portal</p>
        </div>
        <button
          type="button"
          onClick={() => setMobileMenuOpen(true)}
          aria-label="Open menu"
          className="rounded-lg border border-[#E2E8F0] p-2 text-[#475569] hover:bg-[#F1F5F9]"
        >
          <Menu className="h-5 w-5" />
        </button>
      </header>

      {mobileMenuOpen && (
        <div
          onClick={() => setMobileMenuOpen(false)}
          className="fixed inset-0 z-30 bg-slate-900/40 md:hidden"
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-40 flex w-60 shrink-0 flex-col justify-between border-r border-[#E2E8F0] bg-white p-4 transition-transform duration-200 md:static md:translate-x-0 ${
          mobileMenuOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div>
          <div className="flex items-center justify-between px-2 py-2">
            <div>
              <h1 className="text-xl font-bold text-[#4F46E5]">CampusResolve</h1>
              <p className="text-xs text-[#64748B]">Administrator Portal</p>
            </div>
            <button
              type="button"
              onClick={() => setMobileMenuOpen(false)}
              aria-label="Close menu"
              className="rounded-lg p-1 text-[#64748B] hover:bg-[#F1F5F9] md:hidden"
            >
              <X className="h-5 w-5" />
            </button>
          </div>

          <div className="mt-4 flex items-center gap-3 rounded-xl bg-[#F1F5F9] p-3">
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-[#4F46E5] text-sm font-bold text-white">
              {user.fullName.charAt(0).toUpperCase()}
            </div>
            <div className="min-w-0">
              <p className="truncate text-xs font-bold text-[#0F172A]">
                {user.fullName}
              </p>
              <p className="truncate text-[11px] text-[#64748B]">Administrator</p>
            </div>
          </div>

          <nav className="mt-6 space-y-1">
            {[
              { id: 'overview', label: 'Overview', icon: LayoutDashboard },
              { id: 'manage', label: 'Manage Complaints', icon: ListChecks },
            ].map(({ id, label, icon: Icon }) => (
              <button
                key={id}
                onClick={() => {
                  setTab(id as typeof tab);
                  setMobileMenuOpen(false);
                }}
                className={`flex w-full items-center gap-2.5 rounded-xl px-3 py-2.5 text-sm font-semibold transition ${
                  tab === id
                    ? 'bg-[#EEF2FF] text-[#4F46E5]'
                    : 'text-[#475569] hover:bg-[#F1F5F9]'
                }`}
              >
                <Icon className="h-4 w-4" />
                {label}
              </button>
            ))}
          </nav>
        </div>

        <button
          onClick={onLogout}
          className="flex w-full items-center gap-2 rounded-xl border border-[#E2E8F0] px-3 py-2 text-xs font-semibold text-[#475569] hover:bg-[#F1F5F9]"
        >
          <LogOut className="h-4 w-4" />
          Sign Out
        </button>
      </aside>

      <main className="min-w-0 flex-1 p-4 sm:p-6 lg:p-8">
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-[#64748B]">Total Complaints</p>
            <p className="mt-1 text-3xl font-bold text-[#0F172A]">{stats.total}</p>
          </div>
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-[#D97706]">Pending</p>
            <p className="mt-1 text-3xl font-bold text-[#D97706]">{stats.pending}</p>
          </div>
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-[#DC2626]">Escalated / &gt;48h</p>
            <p className="mt-1 text-3xl font-bold text-[#DC2626]">{stats.overdue}</p>
          </div>
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-[#059669]">Resolved</p>
            <p className="mt-1 text-3xl font-bold text-[#059669]">{stats.resolved}</p>
          </div>
        </div>

        {tab === 'overview' ? (
          <div className="mt-6">
            <AnalyticsCharts complaints={complaints} />
          </div>
        ) : (
          <>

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
          </>
        )}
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
