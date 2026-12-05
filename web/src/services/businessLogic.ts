import { Complaint, ComplaintCategory, Department, Priority } from '../types';

export const CATEGORY_LABELS: Record<ComplaintCategory, string> = {
  INFRASTRUCTURE: 'Infrastructure',
  ACADEMIC: 'Academic',
  HOSTEL: 'Hostel',
  IT_NETWORK: 'IT & Network',
  SANITATION: 'Sanitation',
  SECURITY: 'Security',
  OTHER: 'Other',
};

export const DEPARTMENT_LABELS: Record<Department, string> = {
  MAINTENANCE: 'Maintenance & Engineering',
  ACADEMIC_AFFAIRS: 'Academic Affairs',
  HOSTEL_MANAGEMENT: 'Hostel Management',
  IT_SUPPORT: 'IT Support',
  HOUSEKEEPING: 'Housekeeping & Sanitation',
  CAMPUS_SECURITY: 'Campus Security',
  GENERAL_ADMIN: 'General Administration',
};

export function routeDepartment(category: ComplaintCategory): Department {
  switch (category) {
    case 'INFRASTRUCTURE':
      return 'MAINTENANCE';
    case 'ACADEMIC':
      return 'ACADEMIC_AFFAIRS';
    case 'HOSTEL':
      return 'HOSTEL_MANAGEMENT';
    case 'IT_NETWORK':
      return 'IT_SUPPORT';
    case 'SANITATION':
      return 'HOUSEKEEPING';
    case 'SECURITY':
      return 'CAMPUS_SECURITY';
    default:
      return 'GENERAL_ADMIN';
  }
}

const HIGH_KEYWORDS = [
  'fire', 'spark', 'electric', 'shock', 'leak', 'flood', 'broken', 'urgent',
  'emergency', 'hazard', 'unsafe', 'theft', 'harassment', 'ragging', 'outage',
  'collapse', 'injury', 'short circuit', 'gas', 'waterlogging'
];

const MEDIUM_KEYWORDS = [
  'slow', 'wifi', 'network', 'projector', 'ac', 'air conditioning', 'fan',
  'light', 'dirty', 'clean', 'clogged', 'delay', 'schedule', 'exam', 'grade',
  'bench', 'chair', 'door', 'window', 'lock', 'noise'
];

export function classifyPriority(title: string, description: string, category: ComplaintCategory): Priority {
  const text = `${title} ${description}`.toLowerCase();
  if (category === 'SECURITY' || HIGH_KEYWORDS.some((kw) => text.includes(kw))) {
    return 'HIGH';
  }
  if (MEDIUM_KEYWORDS.some((kw) => text.includes(kw))) {
    return 'MEDIUM';
  }
  return 'LOW';
}

function tokenize(text: string): Set<string> {
  return new Set(
    text
      .toLowerCase()
      .replace(/[^a-z0-9\s]/g, ' ')
      .split(/\s+/)
      .filter((w) => w.length > 2)
  );
}

export function findPotentialDuplicates(
  title: string,
  description: string,
  existing: Complaint[],
  threshold = 0.35
): Complaint[] {
  const targetTokens = tokenize(`${title} ${description}`);
  if (targetTokens.size === 0) return [];

  return existing
    .filter((c) => c.status !== 'RESOLVED')
    .map((c) => {
      const cTokens = tokenize(`${c.title} ${c.description}`);
      let intersection = 0;
      targetTokens.forEach((t) => {
        if (cTokens.has(t)) intersection++;
      });
      const union = new Set([...targetTokens, ...cTokens]).size;
      const similarity = union === 0 ? 0 : intersection / union;
      return { complaint: c, similarity };
    })
    .filter((item) => item.similarity >= threshold)
    .sort((a, b) => b.similarity - a.similarity)
    .slice(0, 3)
    .map((item) => item.complaint);
}

export function isOverdue48Hours(complaint: Complaint): boolean {
  if (complaint.status === 'RESOLVED') return false;
  const created = new Date(complaint.createdAt).getTime();
  if (Number.isNaN(created)) return false;
  return Date.now() - created > 48 * 60 * 60 * 1000;
}

export async function compressImageToBase64(file: File): Promise<string> {
  const MAX_DIM = 1024;
  const MAX_BYTES = 550000;

  const dataUrl = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(new Error('Failed to read image file.'));
    reader.readAsDataURL(file);
  });

  const img = await new Promise<HTMLImageElement>((resolve, reject) => {
    const image = new Image();
    image.onload = () => resolve(image);
    image.onerror = () => reject(new Error('Invalid image format.'));
    image.src = dataUrl;
  });

  let { width, height } = img;
  if (width > MAX_DIM || height > MAX_DIM) {
    const ratio = Math.min(MAX_DIM / width, MAX_DIM / height);
    width = Math.round(width * ratio);
    height = Math.round(height * ratio);
  }

  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) throw new Error('Canvas not supported.');
  ctx.drawImage(img, 0, 0, width, height);

  let quality = 0.78;
  let base64 = '';
  while (quality >= 0.3) {
    const jpegUrl = canvas.toDataURL('image/jpeg', quality);
    base64 = jpegUrl.split(',')[1] || '';
    if (base64.length <= MAX_BYTES) {
      return base64;
    }
    quality -= 0.12;
  }
  throw new Error('Compressed image exceeds Firestore 550 KB limit.');
}
