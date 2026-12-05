import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  FilePlus2,
  LayoutDashboard,
  ListChecks,
  LogOut,
  Menu,
  MessageSquare,
  ThumbsUp,
  Upload,
  X,
} from 'lucide-react';
import { AnalyticsCharts } from './AnalyticsCharts';
import {
  CATEGORY_LABELS,
  classifyPriority,
  DEPARTMENT_LABELS,
  findPotentialDuplicates,
  isOverdue48Hours,
  routeDepartment,
} from '../services/businessLogic';
import {
  fetchAllComplaints,
  submitComplaint,
  upvoteComplaint,
} from '../services/complaintService';
import { Complaint, ComplaintCategory, UserProfile } from '../types';
import { ComplaintDetailModal } from './ComplaintDetailModal';

interface Props {
  user: UserProfile;
  onLogout: () => void;
}

export const StudentDashboard: React.FC<Props> = ({ user, onLogout }) => {
  const [tab, setTab] = useState<'overview' | 'my' | 'feed' | 'new'>('overview');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [complaints, setComplaints] = useState<Complaint[]>([]);
  const [loading, setLoading] = useState(true);
  const [selected, setSelected] = useState<Complaint | null>(null);

  // New complaint form
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState<ComplaintCategory>('INFRASTRUCTURE');
  const [location, setLocation] = useState('');
  const [beforeImage, setBeforeImage] = useState<File | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState('');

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

  const myComplaints = useMemo(
    () => complaints.filter((c) => c.studentUid === user.uid),
    [complaints, user.uid]
  );

  const duplicates = useMemo(
    () => findPotentialDuplicates(title, description, complaints),
    [title, description, complaints]
  );

  const predictedPriority = useMemo(
    () => classifyPriority(title, description, category),
    [title, description, category]
  );

  const predictedDepartment = useMemo(() => routeDepartment(category), [category]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError('');
    setSubmitting(true);
    try {
      await submitComplaint({
        student: user,
        title,
        description,
        category,
        location,
        beforeImage,
      });
      setTitle('');
      setDescription('');
      setLocation('');
      setBeforeImage(null);
      await loadComplaints();
      setTab('my');
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Submission failed.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleUpvote = async (c: Complaint) => {
    if (c.upvotedBy.includes(user.uid) || c.status === 'RESOLVED') return;
    await upvoteComplaint(c.id, user.uid);
    await loadComplaints();
  };

  const stats = useMemo(() => {
    const total = myComplaints.length;
    const pending = myComplaints.filter((c) => c.status === 'PENDING').length;
    const inProgress = myComplaints.filter((c) => c.status === 'IN_PROGRESS').length;
    const resolved = myComplaints.filter((c) => c.status === 'RESOLVED').length;
    return { total, pending, inProgress, resolved };
  }, [myComplaints]);

  const displayed = tab === 'my' ? myComplaints : complaints;

  return (
    <div className="flex min-h-screen flex-col overflow-x-hidden bg-[#F6F8FC] md:flex-row">
      {/* Mobile Top Header */}
      <header className="flex items-center justify-between border-b border-[#E2E8F0] bg-white px-4 py-3 md:hidden">
        <div>
          <h1 className="text-lg font-bold text-[#4F46E5]">CampusResolve</h1>
          <p className="text-[11px] text-[#64748B]">Student Portal</p>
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

      {/* Mobile Backdrop */}
      {mobileMenuOpen && (
        <div
          onClick={() => setMobileMenuOpen(false)}
          className="fixed inset-0 z-30 bg-slate-900/40 md:hidden"
        />
      )}

      {/* Left Sidebar (collapsible drawer on mobile, fixed 240px on md+) */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 flex w-60 shrink-0 flex-col justify-between border-r border-[#E2E8F0] bg-white p-4 transition-transform duration-200 md:static md:translate-x-0 ${
          mobileMenuOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div>
          <div className="flex items-center justify-between px-2 py-2">
            <div>
              <h1 className="text-xl font-bold text-[#4F46E5]">CampusResolve</h1>
              <p className="text-xs text-[#64748B]">Student Portal</p>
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
              <p className="truncate text-[11px] text-[#64748B]">
                {user.identifier || user.email}
              </p>
            </div>
          </div>

          <nav className="mt-6 space-y-1">
            {[
              { id: 'overview', label: 'Overview', icon: LayoutDashboard },
              { id: 'new', label: 'New Complaint', icon: FilePlus2 },
              { id: 'my', label: 'My Complaints', icon: ListChecks },
              { id: 'feed', label: 'Campus Feed', icon: MessageSquare },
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
        {/* Stats */}
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-[#64748B]">My Complaints</p>
            <p className="mt-1 text-3xl font-bold text-[#0F172A]">{stats.total}</p>
          </div>
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-[#D97706]">Pending</p>
            <p className="mt-1 text-3xl font-bold text-[#D97706]">{stats.pending}</p>
          </div>
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-4 shadow-xs">
            <p className="text-xs font-medium text-[#4F46E5]">In Progress</p>
            <p className="mt-1 text-3xl font-bold text-[#4F46E5]">{stats.inProgress}</p>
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
        ) : tab === 'new' ? (
          <form
            onSubmit={handleSubmit}
            className="mt-6 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs"
          >
            <h2 className="text-lg font-bold text-slate-900">Register New Complaint</h2>
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700">Title *</label>
                <input
                  type="text"
                  required
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="e.g., Broken water cooler in Block B"
                  className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">Category *</label>
                <select
                  value={category}
                  onChange={(e) => setCategory(e.target.value as ComplaintCategory)}
                  className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                >
                  {Object.entries(CATEGORY_LABELS).map(([k, label]) => (
                    <option key={k} value={k}>
                      {label}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="mt-4">
              <label className="block text-xs font-semibold text-slate-700">Location *</label>
              <input
                type="text"
                required
                value={location}
                onChange={(e) => setLocation(e.target.value)}
                placeholder="e.g., Academic Block B, 2nd Floor"
                className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>

            <div className="mt-4">
              <label className="block text-xs font-semibold text-slate-700">Description *</label>
              <textarea
                required
                rows={4}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Describe the issue in detail..."
                className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>

            <div className="mt-4 flex flex-wrap items-center gap-3 rounded-xl bg-slate-50 p-3 text-xs text-slate-600">
              <span>
                Auto-Routed Department:{' '}
                <strong className="text-slate-900">
                  {DEPARTMENT_LABELS[predictedDepartment]}
                </strong>
              </span>
              <span>•</span>
              <span>
                Predicted Priority:{' '}
                <strong className="text-indigo-700">{predictedPriority}</strong>
              </span>
            </div>

            {duplicates.length > 0 && (
              <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
                <p className="font-semibold">Similar open complaints detected:</p>
                <ul className="mt-1 list-disc pl-4">
                  {duplicates.map((d) => (
                    <li key={d.id}>
                      {d.title} ({d.location}) – {d.upvoteCount} upvotes
                    </li>
                  ))}
                </ul>
              </div>
            )}

            <div className="mt-4">
              <label className="block text-xs font-semibold text-slate-700">
                Before Photo Evidence (Optional, auto-compressed)
              </label>
              <label className="mt-1 flex cursor-pointer items-center gap-2 rounded-lg border border-dashed border-slate-300 px-4 py-3 text-xs text-slate-600 hover:bg-slate-50">
                <Upload className="h-4 w-4 text-indigo-600" />
                <span>{beforeImage ? beforeImage.name : 'Choose an image file...'}</span>
                <input
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={(e) => setBeforeImage(e.target.files?.[0] || null)}
                />
              </label>
            </div>

            {formError && <p className="mt-3 text-xs text-red-600">{formError}</p>}

            <button
              type="submit"
              disabled={submitting}
              className="mt-5 rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              {submitting ? 'Submitting...' : 'Submit Complaint'}
            </button>
          </form>
        ) : (
          <div className="mt-6 space-y-3">
            {loading ? (
              <p className="text-sm text-slate-500">Loading complaints...</p>
            ) : displayed.length === 0 ? (
              <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
                No complaints found.
              </div>
            ) : (
              displayed.map((c) => {
                const overdue = isOverdue48Hours(c);
                const alreadyUpvoted = c.upvotedBy.includes(user.uid);
                return (
                  <div
                    key={c.id}
                    className="flex flex-col justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4 shadow-xs sm:flex-row sm:items-center"
                  >
                    <div
                      onClick={() => setSelected(c)}
                      className="cursor-pointer space-y-1"
                    >
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold text-slate-900 hover:text-indigo-600">
                          {c.title}
                        </span>
                        <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                          {c.priority}
                        </span>
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                            c.status === 'RESOLVED'
                              ? 'bg-emerald-100 text-emerald-700'
                              : c.status === 'IN_PROGRESS'
                              ? 'bg-indigo-100 text-indigo-700'
                              : 'bg-amber-100 text-amber-700'
                          }`}
                        >
                          {c.status.replace('_', ' ')}
                        </span>
                        {(c.escalated || overdue) && (
                          <span className="flex items-center gap-1 rounded-full bg-red-100 px-2.5 py-0.5 text-[11px] font-semibold text-red-700">
                            <AlertTriangle className="h-3 w-3" />
                            Escalated
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-slate-500">
                        {CATEGORY_LABELS[c.category]} • {c.location} •{' '}
                        {new Date(c.createdAt).toLocaleDateString()}
                      </p>
                    </div>

                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => handleUpvote(c)}
                        disabled={alreadyUpvoted || c.status === 'RESOLVED'}
                        className={`flex items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-semibold ${
                          alreadyUpvoted
                            ? 'border-indigo-200 bg-indigo-50 text-indigo-700'
                            : 'border-slate-200 text-slate-700 hover:bg-slate-50'
                        } disabled:opacity-60`}
                      >
                        <ThumbsUp className="h-3.5 w-3.5" />
                        {c.upvoteCount}
                      </button>
                      <button
                        onClick={() => setSelected(c)}
                        className="flex items-center gap-1 rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-200"
                      >
                        {c.status === 'RESOLVED' ? (
                          <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" />
                        ) : (
                          <Clock className="h-3.5 w-3.5 text-indigo-600" />
                        )}
                        Details
                      </button>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        )}
      </main>

      {selected && (
        <ComplaintDetailModal
          complaint={selected}
          isStudentOwner={selected.studentUid === user.uid}
          onClose={() => setSelected(null)}
          onUpdated={loadComplaints}
        />
      )}
    </div>
  );
};
