import React, { useEffect, useState } from 'react';
import { Clock, Image as ImageIcon, Star, X } from 'lucide-react';
import {
  fetchComplaintImages,
  fetchTimeline,
  submitFeedback,
} from '../services/complaintService';
import { DEPARTMENT_LABELS } from '../services/businessLogic';
import { Complaint, ComplaintImage, TimelineEvent } from '../types';

interface Props {
  complaint: Complaint;
  isStudentOwner: boolean;
  onClose: () => void;
  onUpdated: () => void;
}

export const ComplaintDetailModal: React.FC<Props> = ({
  complaint,
  isStudentOwner,
  onClose,
  onUpdated,
}) => {
  const [timeline, setTimeline] = useState<TimelineEvent[]>([]);
  const [images, setImages] = useState<ComplaintImage[]>([]);
  const [loading, setLoading] = useState(true);
  const [rating, setRating] = useState<number>(complaint.feedbackRating || 5);
  const [comment, setComment] = useState<string>(complaint.feedbackComment || '');
  const [savingFeedback, setSavingFeedback] = useState(false);
  const [feedbackError, setFeedbackError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([fetchTimeline(complaint.id), fetchComplaintImages(complaint.id)])
      .then(([tl, imgs]) => {
        if (!active) return;
        setTimeline(tl);
        setImages(imgs);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [complaint.id]);

  const handleFeedback = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingFeedback(true);
    setFeedbackError('');
    try {
      await submitFeedback(complaint.id, rating, comment);
      onUpdated();
      onClose();
    } catch (err) {
      setFeedbackError(err instanceof Error ? err.message : 'Failed to submit feedback.');
    } finally {
      setSavingFeedback(false);
    }
  };

  const beforeImages = images.filter((i) => i.evidenceType === 'BEFORE');
  const afterImages = images.filter((i) => i.evidenceType === 'AFTER');

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
      <div className="max-h-[90vh] w-full max-w-3xl overflow-y-auto rounded-2xl bg-white shadow-2xl">
        <div className="sticky top-0 z-10 flex items-center justify-between border-b border-slate-200 bg-white px-6 py-4">
          <div>
            <h3 className="text-lg font-bold text-slate-900">{complaint.title}</h3>
            <p className="text-xs text-slate-500">
              {DEPARTMENT_LABELS[complaint.department]} • {complaint.location}
            </p>
          </div>
          <button
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-6 p-6">
          <div className="rounded-xl bg-slate-50 p-4 text-sm text-slate-700">
            <p className="whitespace-pre-wrap">{complaint.description}</p>
            {complaint.adminRemarks && (
              <div className="mt-3 border-t border-slate-200 pt-3 text-xs text-slate-600">
                <span className="font-semibold text-slate-800">Admin Remarks: </span>
                {complaint.adminRemarks}
              </div>
            )}
          </div>

          {/* Photo Evidence */}
          <div>
            <h4 className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-800">
              <ImageIcon className="h-4 w-4 text-indigo-600" />
              Before & After Photo Evidence
            </h4>
            {loading ? (
              <p className="text-sm text-slate-500">Loading evidence...</p>
            ) : images.length === 0 ? (
              <p className="rounded-lg border border-dashed border-slate-200 p-4 text-center text-xs text-slate-500">
                No photo evidence uploaded for this complaint.
              </p>
            ) : (
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="rounded-xl border border-slate-200 p-3">
                  <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-amber-700">
                    Before ({beforeImages.length})
                  </p>
                  {beforeImages.length === 0 ? (
                    <p className="text-xs text-slate-400">No before photo.</p>
                  ) : (
                    beforeImages.map((img) => (
                      <img
                        key={img.id}
                        src={`data:${img.mimeType};base64,${img.base64Data}`}
                        alt={img.originalFileName}
                        className="mb-2 max-h-56 w-full rounded-lg object-cover"
                      />
                    ))
                  )}
                </div>
                <div className="rounded-xl border border-slate-200 p-3">
                  <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-emerald-700">
                    After ({afterImages.length})
                  </p>
                  {afterImages.length === 0 ? (
                    <p className="text-xs text-slate-400">No after photo yet.</p>
                  ) : (
                    afterImages.map((img) => (
                      <img
                        key={img.id}
                        src={`data:${img.mimeType};base64,${img.base64Data}`}
                        alt={img.originalFileName}
                        className="mb-2 max-h-56 w-full rounded-lg object-cover"
                      />
                    ))
                  )}
                </div>
              </div>
            )}
          </div>

          {/* Timeline */}
          <div>
            <h4 className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-800">
              <Clock className="h-4 w-4 text-indigo-600" />
              Resolution Timeline
            </h4>
            <div className="space-y-3 border-l-2 border-indigo-100 pl-4">
              {timeline.map((ev) => (
                <div key={ev.id} className="relative">
                  <span className="absolute -left-[21px] top-1.5 h-2.5 w-2.5 rounded-full bg-indigo-600" />
                  <div className="flex flex-wrap items-center gap-2 text-xs">
                    <span className="font-semibold text-slate-900">{ev.status}</span>
                    <span className="text-slate-400">•</span>
                    <span className="text-slate-600">{ev.actorName}</span>
                    <span className="text-slate-400">•</span>
                    <span className="text-slate-400">
                      {new Date(ev.createdAt).toLocaleString()}
                    </span>
                  </div>
                  <p className="mt-0.5 text-sm text-slate-700">{ev.note}</p>
                </div>
              ))}
            </div>
          </div>

          {/* Student Feedback */}
          {isStudentOwner && complaint.status === 'RESOLVED' && (
            <form
              onSubmit={handleFeedback}
              className="rounded-xl border border-emerald-200 bg-emerald-50/50 p-4"
            >
              <h4 className="mb-2 text-sm font-semibold text-slate-900">
                Rate Resolution Quality
              </h4>
              <div className="mb-3 flex items-center gap-1">
                {[1, 2, 3, 4, 5].map((star) => (
                  <button
                    key={star}
                    type="button"
                    onClick={() => setRating(star)}
                    className="p-1"
                  >
                    <Star
                      className={`h-6 w-6 ${
                        star <= rating
                          ? 'fill-amber-400 text-amber-400'
                          : 'text-slate-300'
                      }`}
                    />
                  </button>
                ))}
              </div>
              <textarea
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                rows={2}
                placeholder="Share your feedback on the resolution..."
                className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
              {feedbackError && (
                <p className="mt-1 text-xs text-red-600">{feedbackError}</p>
              )}
              <button
                type="submit"
                disabled={savingFeedback}
                className="mt-2 rounded-lg bg-emerald-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
              >
                {savingFeedback ? 'Saving...' : 'Submit Feedback'}
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
