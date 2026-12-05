import {
  addDoc,
  arrayUnion,
  collection,
  doc,
  getDocs,
  increment,
  orderBy,
  query,
  setDoc,
  updateDoc,
  where,
} from 'firebase/firestore';
import { db } from '../firebase';
import {
  Complaint,
  ComplaintCategory,
  ComplaintImage,
  ComplaintStatus,
  EvidenceType,
  Priority,
  TimelineEvent,
  UserProfile,
} from '../types';
import {
  classifyPriority,
  compressImageToBase64,
  DEPARTMENT_LABELS,
  routeDepartment,
} from './businessLogic';

function mapComplaint(id: string, data: Record<string, unknown>): Complaint {
  return {
    id,
    studentUid: String(data.studentUid || ''),
    studentName: String(data.studentName || 'Student'),
    title: String(data.title || ''),
    description: String(data.description || ''),
    category: (data.category as ComplaintCategory) || 'OTHER',
    department: (data.department as Complaint['department']) || 'GENERAL_ADMIN',
    location: String(data.location || ''),
    priority: (data.priority as Priority) || 'LOW',
    status: (data.status as ComplaintStatus) || 'PENDING',
    upvoteCount: Number(data.upvoteCount || 0),
    upvotedBy: Array.isArray(data.upvotedBy) ? data.upvotedBy.map(String) : [],
    escalated: Boolean(data.escalated),
    adminRemarks: String(data.adminRemarks || ''),
    createdAt: String(data.createdAt || new Date().toISOString()),
    updatedAt: String(data.updatedAt || new Date().toISOString()),
    feedbackRating: data.feedbackRating != null ? Number(data.feedbackRating) : null,
    feedbackComment: data.feedbackComment != null ? String(data.feedbackComment) : null,
  };
}

export async function fetchAllComplaints(): Promise<Complaint[]> {
  const q = query(collection(db, 'complaints'), orderBy('createdAt', 'desc'));
  const snap = await getDocs(q);
  return snap.docs.map((d) => mapComplaint(d.id, d.data() as Record<string, unknown>));
}

export async function fetchStudentComplaints(studentUid: string): Promise<Complaint[]> {
  const q = query(
    collection(db, 'complaints'),
    where('studentUid', '==', studentUid),
    orderBy('createdAt', 'desc')
  );
  const snap = await getDocs(q);
  return snap.docs.map((d) => mapComplaint(d.id, d.data() as Record<string, unknown>));
}

export async function submitComplaint(params: {
  student: UserProfile;
  title: string;
  description: string;
  category: ComplaintCategory;
  location: string;
  beforeImage?: File | null;
}): Promise<Complaint> {
  const { student, title, description, category, location, beforeImage } = params;
  if (title.trim().length < 4) throw new Error('Title must be at least 4 characters.');
  if (description.trim().length < 10) throw new Error('Description must be at least 10 characters.');
  if (location.trim().length < 2) throw new Error('Location is required.');

  const department = routeDepartment(category);
  const priority = classifyPriority(title, description, category);
  const now = new Date().toISOString();

  const payload = {
    studentUid: student.uid,
    studentName: student.fullName,
    title: title.trim(),
    description: description.trim(),
    category,
    department,
    location: location.trim(),
    priority,
    status: 'PENDING' as ComplaintStatus,
    upvoteCount: 0,
    upvotedBy: [] as string[],
    escalated: false,
    adminRemarks: '',
    createdAt: now,
    updatedAt: now,
    feedbackRating: null,
    feedbackComment: null,
  };

  const docRef = await addDoc(collection(db, 'complaints'), payload);

  await setDoc(doc(db, 'complaints', docRef.id, 'timeline', 'initial'), {
    status: 'PENDING',
    note: `Complaint registered and routed to ${DEPARTMENT_LABELS[department]}.`,
    actorName: student.fullName,
    createdAt: now,
  });

  if (beforeImage) {
    await uploadComplaintImage(docRef.id, 'BEFORE', beforeImage, student.uid);
  }

  return mapComplaint(docRef.id, payload);
}

export async function upvoteComplaint(complaintId: string, studentUid: string): Promise<void> {
  await updateDoc(doc(db, 'complaints', complaintId), {
    upvotedBy: arrayUnion(studentUid),
    upvoteCount: increment(1),
    updatedAt: new Date().toISOString(),
  });
}

export async function submitFeedback(
  complaintId: string,
  rating: number,
  comment: string
): Promise<void> {
  if (rating < 1 || rating > 5) throw new Error('Rating must be between 1 and 5.');
  await updateDoc(doc(db, 'complaints', complaintId), {
    feedbackRating: rating,
    feedbackComment: comment.trim(),
    updatedAt: new Date().toISOString(),
  });
}

export async function adminUpdateComplaint(params: {
  complaintId: string;
  status: ComplaintStatus;
  priority: Priority;
  escalated: boolean;
  adminRemarks: string;
  actorName: string;
  afterImage?: File | null;
  adminUid: string;
}): Promise<void> {
  const {
    complaintId,
    status,
    priority,
    escalated,
    adminRemarks,
    actorName,
    afterImage,
    adminUid,
  } = params;
  const now = new Date().toISOString();

  await updateDoc(doc(db, 'complaints', complaintId), {
    status,
    priority,
    escalated,
    adminRemarks: adminRemarks.trim(),
    updatedAt: now,
  });

  await addDoc(collection(db, 'complaints', complaintId, 'timeline'), {
    status,
    note: adminRemarks.trim() || `Status updated to ${status.replace('_', ' ')}.`,
    actorName,
    createdAt: now,
  });

  if (afterImage) {
    await uploadComplaintImage(complaintId, 'AFTER', afterImage, adminUid);
  }
}

export async function fetchTimeline(complaintId: string): Promise<TimelineEvent[]> {
  const q = query(
    collection(db, 'complaints', complaintId, 'timeline'),
    orderBy('createdAt', 'asc')
  );
  const snap = await getDocs(q);
  return snap.docs.map((d) => {
    const data = d.data();
    return {
      id: d.id,
      status: (data.status as ComplaintStatus) || 'PENDING',
      note: String(data.note || ''),
      actorName: String(data.actorName || 'System'),
      createdAt: String(data.createdAt || ''),
    };
  });
}

export async function uploadComplaintImage(
  complaintId: string,
  evidenceType: EvidenceType,
  file: File,
  uploadedByUid: string
): Promise<void> {
  const base64Data = await compressImageToBase64(file);
  await addDoc(collection(db, 'complaints', complaintId, 'images'), {
    evidenceType,
    originalFileName: file.name,
    mimeType: 'image/jpeg',
    base64Data,
    uploadedByUid,
    uploadedAt: new Date().toISOString(),
  });
}

export async function fetchComplaintImages(complaintId: string): Promise<ComplaintImage[]> {
  const snap = await getDocs(collection(db, 'complaints', complaintId, 'images'));
  return snap.docs.map((d) => {
    const data = d.data();
    return {
      id: d.id,
      evidenceType: (data.evidenceType as EvidenceType) || 'BEFORE',
      originalFileName: String(data.originalFileName || 'photo.jpg'),
      mimeType: String(data.mimeType || 'image/jpeg'),
      base64Data: String(data.base64Data || ''),
      uploadedByUid: String(data.uploadedByUid || ''),
      uploadedAt: String(data.uploadedAt || ''),
    };
  });
}
