import {
  createUserWithEmailAndPassword,
  signInWithEmailAndPassword,
  signOut,
} from 'firebase/auth';
import { doc, getDoc, setDoc } from 'firebase/firestore';
import { auth, db } from '../firebase';
import { Role, UserProfile } from '../types';

export async function loginUser(
  emailInput: string,
  password: string,
  expectedRole: Role
): Promise<UserProfile> {
  const cleanEmail = emailInput.includes('@')
    ? emailInput.trim()
    : `${emailInput.trim()}@campus.edu`;

  const cred = await signInWithEmailAndPassword(auth, cleanEmail, password);
  const userDocRef = doc(db, 'users', cred.user.uid);
  const snap = await getDoc(userDocRef);

  if (!snap.exists()) {
    await signOut(auth);
    throw new Error(`User profile not found in Firestore (users/${cred.user.uid}).`);
  }

  const data = snap.data();
  const actualRole = String(data.role || 'STUDENT').trim().toUpperCase() as Role;

  if (actualRole !== expectedRole) {
    await signOut(auth);
    throw new Error(
      `Account belongs to ${actualRole} role. Please select the correct login tab.`
    );
  }

  return {
    uid: cred.user.uid,
    username: String(data.username || cleanEmail),
    fullName: String(data.fullName || data.name || data.username || cleanEmail),
    email: String(data.email || cred.user.email || cleanEmail),
    role: actualRole,
    identifier: String(data.identifier || ''),
    departmentOrOffice: String(data.departmentOrOffice || ''),
    createdAt: data.createdAt ? String(data.createdAt) : undefined,
  };
}

export async function registerStudent(params: {
  username: string;
  fullName: string;
  email: string;
  password: string;
  rollNumber: string;
  department: string;
}): Promise<UserProfile> {
  const { username, fullName, email, password, rollNumber, department } = params;
  if (username.trim().length < 3) throw new Error('Username must be at least 3 characters.');
  if (fullName.trim().length < 2) throw new Error('Full Name must be at least 2 characters.');
  if (!email.includes('@') || !email.includes('.')) throw new Error('Enter a valid email address.');
  if (password.length < 6) throw new Error('Password must be at least 6 characters.');
  if (rollNumber.trim().length < 2) throw new Error('Roll Number is required.');
  if (department.trim().length < 2) throw new Error('Department is required.');

  const cred = await createUserWithEmailAndPassword(auth, email.trim(), password);
  const profile: UserProfile = {
    uid: cred.user.uid,
    username: username.trim(),
    fullName: fullName.trim(),
    email: email.trim(),
    role: 'STUDENT',
    identifier: rollNumber.trim(),
    departmentOrOffice: department.trim(),
    createdAt: new Date().toISOString(),
  };

  await setDoc(doc(db, 'users', cred.user.uid), profile);
  return profile;
}

export async function logoutUser(): Promise<void> {
  await signOut(auth);
}
