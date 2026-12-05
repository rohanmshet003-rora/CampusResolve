export type Role = 'STUDENT' | 'ADMIN';

export type ComplaintCategory =
  | 'INFRASTRUCTURE'
  | 'ACADEMIC'
  | 'HOSTEL'
  | 'IT_NETWORK'
  | 'SANITATION'
  | 'SECURITY'
  | 'OTHER';

export type Department =
  | 'MAINTENANCE'
  | 'ACADEMIC_AFFAIRS'
  | 'HOSTEL_MANAGEMENT'
  | 'IT_SUPPORT'
  | 'HOUSEKEEPING'
  | 'CAMPUS_SECURITY'
  | 'GENERAL_ADMIN';

export type Priority = 'HIGH' | 'MEDIUM' | 'LOW';

export type ComplaintStatus = 'PENDING' | 'IN_PROGRESS' | 'RESOLVED';

export type EvidenceType = 'BEFORE' | 'AFTER';

export interface UserProfile {
  uid: string;
  username: string;
  fullName: string;
  email: string;
  role: Role;
  identifier: string;
  departmentOrOffice: string;
  createdAt?: string;
}

export interface Complaint {
  id: string;
  studentUid: string;
  studentName: string;
  title: string;
  description: string;
  category: ComplaintCategory;
  department: Department;
  location: string;
  priority: Priority;
  status: ComplaintStatus;
  upvoteCount: number;
  upvotedBy: string[];
  escalated: boolean;
  adminRemarks: string;
  createdAt: string;
  updatedAt: string;
  feedbackRating: number | null;
  feedbackComment: string | null;
}

export interface TimelineEvent {
  id: string;
  status: ComplaintStatus;
  note: string;
  actorName: string;
  createdAt: string;
}

export interface ComplaintImage {
  id: string;
  evidenceType: EvidenceType;
  originalFileName: string;
  mimeType: string;
  base64Data: string;
  uploadedByUid: string;
  uploadedAt: string;
}
