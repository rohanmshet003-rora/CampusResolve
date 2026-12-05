import React, { useMemo } from 'react';
import { CATEGORY_LABELS } from '../services/businessLogic';
import { Complaint, ComplaintCategory } from '../types';

interface Props {
  complaints: Complaint[];
}

export const AnalyticsCharts: React.FC<Props> = ({ complaints }) => {
  const categoryCounts = useMemo(() => {
    const map = new Map<ComplaintCategory, number>();
    (Object.keys(CATEGORY_LABELS) as ComplaintCategory[]).forEach((k) => map.set(k, 0));
    complaints.forEach((c) => map.set(c.category, (map.get(c.category) || 0) + 1));
    return Array.from(map.entries()).sort((a, b) => b[1] - a[1]);
  }, [complaints]);

  const maxCat = Math.max(1, ...categoryCounts.map(([, v]) => v));

  const statusCounts = useMemo(() => {
    const pending = complaints.filter((c) => c.status === 'PENDING').length;
    const inProgress = complaints.filter((c) => c.status === 'IN_PROGRESS').length;
    const resolved = complaints.filter((c) => c.status === 'RESOLVED').length;
    const total = Math.max(1, complaints.length);
    return { pending, inProgress, resolved, total };
  }, [complaints]);

  const locationCounts = useMemo(() => {
    const map = new Map<string, number>();
    complaints.forEach((c) => {
      const loc = c.location.trim() || 'Unspecified';
      map.set(loc, (map.get(loc) || 0) + 1);
    });
    return Array.from(map.entries())
      .sort((a, b) => b[1] - a[1])
      .slice(0, 6);
  }, [complaints]);

  const pendingPct = (statusCounts.pending / statusCounts.total) * 100;
  const progressPct = (statusCounts.inProgress / statusCounts.total) * 100;

  return (
    <div className="grid gap-4 lg:grid-cols-3">
      {/* Category Chart */}
      <div className="rounded-2xl border border-[#E2E8F0] bg-white p-5 shadow-xs">
        <h3 className="text-sm font-bold text-[#0F172A]">Complaints by Category</h3>
        <div className="mt-4 space-y-2.5">
          {categoryCounts.map(([cat, count]) => (
            <div key={cat}>
              <div className="flex justify-between text-xs text-[#475569]">
                <span>{CATEGORY_LABELS[cat]}</span>
                <span className="font-semibold text-[#0F172A]">{count}</span>
              </div>
              <div className="mt-1 h-2 w-full overflow-hidden rounded-full bg-[#F1F5F9]">
                <div
                  className="h-full rounded-full bg-[#4F46E5]"
                  style={{ width: `${(count / maxCat) * 100}%` }}
                />
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Status Donut */}
      <div className="flex flex-col justify-between rounded-2xl border border-[#E2E8F0] bg-white p-5 shadow-xs">
        <h3 className="text-sm font-bold text-[#0F172A]">Status Distribution</h3>
        <div className="my-4 flex items-center justify-center">
          <div
            className="relative flex h-36 w-36 items-center justify-center rounded-full"
            style={{
              background:
                complaints.length === 0
                  ? '#F1F5F9'
                  : `conic-gradient(#D97706 0% ${pendingPct}%, #4F46E5 ${pendingPct}% ${
                      pendingPct + progressPct
                    }%, #059669 ${pendingPct + progressPct}% 100%)`,
            }}
          >
            <div className="flex h-24 w-24 flex-col items-center justify-center rounded-full bg-white">
              <span className="text-xl font-bold text-[#0F172A]">
                {complaints.length}
              </span>
              <span className="text-[11px] text-[#64748B]">Total</span>
            </div>
          </div>
        </div>
        <div className="grid grid-cols-3 gap-2 text-center text-xs">
          <div>
            <span className="inline-block h-2 w-2 rounded-full bg-[#D97706]" />{' '}
            Pending ({statusCounts.pending})
          </div>
          <div>
            <span className="inline-block h-2 w-2 rounded-full bg-[#4F46E5]" />{' '}
            Active ({statusCounts.inProgress})
          </div>
          <div>
            <span className="inline-block h-2 w-2 rounded-full bg-[#059669]" />{' '}
            Resolved ({statusCounts.resolved})
          </div>
        </div>
      </div>

      {/* Location Heatmap */}
      <div className="rounded-2xl border border-[#E2E8F0] bg-white p-5 shadow-xs">
        <h3 className="text-sm font-bold text-[#0F172A]">Location Hotspot Heatmap</h3>
        {locationCounts.length === 0 ? (
          <p className="mt-6 text-center text-xs text-[#64748B]">
            No location data available yet.
          </p>
        ) : (
          <div className="mt-4 grid grid-cols-2 gap-2.5">
            {locationCounts.map(([loc, count]) => {
              const hot = count >= 3;
              return (
                <div
                  key={loc}
                  className={`rounded-xl border p-3 ${
                    hot
                      ? 'border-[#FECACA] bg-[#FEE2E2] text-[#DC2626]'
                      : 'border-[#E2E8F0] bg-[#EEF2FF] text-[#4F46E5]'
                  }`}
                >
                  <p className="truncate text-xs font-semibold">{loc}</p>
                  <p className="mt-1 text-lg font-bold">{count}</p>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
