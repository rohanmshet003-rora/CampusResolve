import React, { useState } from 'react';
import { Eye, EyeOff, ShieldCheck, UserCheck } from 'lucide-react';
import { loginUser, registerStudent } from '../services/authService';
import { Role, UserProfile } from '../types';

interface Props {
  onLoginSuccess: (user: UserProfile) => void;
}

export const LoginPage: React.FC<Props> = ({ onLoginSuccess }) => {
  const [role, setRole] = useState<Role>('STUDENT');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const [showRegister, setShowRegister] = useState(false);
  const [regUsername, setRegUsername] = useState('');
  const [regFullName, setRegFullName] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regRoll, setRegRoll] = useState('');
  const [regDept, setRegDept] = useState('');
  const [regPassword, setRegPassword] = useState('');
  const [regError, setRegError] = useState('');

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      let user: UserProfile;
      try {
        user = await loginUser(email, password, role);
      } catch (err) {
        const msg = err instanceof Error ? err.message : '';
        if (
          role === 'STUDENT' &&
          email.trim().toLowerCase() === 'student1@campus.edu' &&
          (msg.includes('invalid-credential') || msg.includes('user-not-found'))
        ) {
          await registerStudent({
            username: 'student1',
            fullName: 'Demo Student',
            email: 'student1@campus.edu',
            password,
            rollNumber: 'CS2024001',
            department: 'Computer Science',
          });
          user = await loginUser(email, password, role);
        } else {
          throw err;
        }
      }
      onLoginSuccess(user);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed.');
    } finally {
      setLoading(false);
    }
  };

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setRegError('');
    setLoading(true);
    try {
      const created = await registerStudent({
        username: regUsername,
        fullName: regFullName,
        email: regEmail,
        password: regPassword,
        rollNumber: regRoll,
        department: regDept,
      });
      setShowRegister(false);
      setRole('STUDENT');
      setEmail(created.email);
      setPassword('');
    } catch (err) {
      setRegError(err instanceof Error ? err.message : 'Registration failed.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-slate-900 via-indigo-950 to-slate-900 p-4">
      <div className="grid w-full max-w-4xl overflow-hidden rounded-2xl bg-white shadow-2xl md:grid-cols-2">
        {/* Left branding panel */}
        <div className="flex flex-col justify-between bg-gradient-to-br from-[#4F46E5] to-[#7C3AED] p-8 text-white">
          <div>
            <span className="inline-block rounded-full bg-white/15 px-3 py-1 text-xs font-semibold tracking-wide">
              CAMPUSRESOLVE
            </span>
            <h1 className="mt-6 text-3xl font-bold leading-tight">
              Smart Campus Complaint Management
            </h1>
            <p className="mt-3 text-sm text-indigo-100">
              Submit, track, and resolve campus issues with automated priority
              classification, smart department routing, and photo evidence.
            </p>
          </div>
          <div className="mt-8 space-y-2 text-xs text-indigo-100">
            <p>• Real-time Cloud Firestore synchronization</p>
            <p>• Role-based Student & Administrator portals</p>
            <p>• Timestamped resolution timeline & 5-star feedback</p>
          </div>
        </div>

        {/* Right login form */}
        <div className="p-8">
          <h2 className="text-2xl font-bold text-slate-900">Sign In</h2>
          <p className="mt-1 text-sm text-slate-500">
            Select your role and enter your Firebase credentials.
          </p>

          <div className="mt-5 grid grid-cols-2 gap-2 rounded-xl bg-slate-100 p-1">
            <button
              type="button"
              onClick={() => {
                setRole('STUDENT');
                setError('');
              }}
              className={`flex items-center justify-center gap-2 rounded-lg py-2 text-sm font-semibold transition ${
                role === 'STUDENT'
                  ? 'bg-white text-indigo-600 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <UserCheck className="h-4 w-4" />
              Student
            </button>
            <button
              type="button"
              onClick={() => {
                setRole('ADMIN');
                setError('');
              }}
              className={`flex items-center justify-center gap-2 rounded-lg py-2 text-sm font-semibold transition ${
                role === 'ADMIN'
                  ? 'bg-white text-indigo-600 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <ShieldCheck className="h-4 w-4" />
              Admin
            </button>
          </div>

          <form onSubmit={handleLogin} className="mt-5 space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Email Address
              </label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@campus.edu"
                className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Password
              </label>
              <div className="relative mt-1">
                <input
                  type={showPassword ? 'text' : 'password'}
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 pr-10 text-sm focus:border-indigo-500 focus:outline-none"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-2.5 top-2.5 text-slate-400 hover:text-slate-600"
                >
                  {showPassword ? (
                    <EyeOff className="h-4 w-4" />
                  ) : (
                    <Eye className="h-4 w-4" />
                  )}
                </button>
              </div>
            </div>

            {error && (
              <p className="rounded-lg bg-red-50 px-3 py-2 text-xs text-red-600">
                {error}
              </p>
            )}

            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
            >
              {loading ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          {role === 'STUDENT' && (
            <p className="mt-4 text-center text-xs text-slate-500">
              New student?{' '}
              <button
                type="button"
                onClick={() => setShowRegister(true)}
                className="font-semibold text-[#4F46E5] hover:underline"
              >
                Create an account
              </button>
            </p>
          )}

          {/* Quick Demo Access (matching Java LoginFrame) */}
          <div className="mt-5 rounded-xl border border-[#E2E8F0] bg-[#F1F5F9] p-3">
            <p className="mb-2 text-xs font-bold text-[#475569]">
              Quick Demo Access:
            </p>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => {
                  setRole('STUDENT');
                  setEmail('student1@campus.edu');
                  setPassword('student123');
                  setError('');
                }}
                className="rounded-lg border border-[#E2E8F0] bg-white py-1.5 text-xs font-bold text-[#0F172A] hover:bg-[#E2E8F0]"
              >
                Demo Student
              </button>
              <button
                type="button"
                onClick={() => {
                  setRole('ADMIN');
                  setEmail('admin@campusresolve.com');
                  setPassword('Admin@123');
                  setError('');
                }}
                className="rounded-lg border border-[#E2E8F0] bg-white py-1.5 text-xs font-bold text-[#0F172A] hover:bg-[#E2E8F0]"
              >
                Demo Admin
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Registration Modal */}
      {showRegister && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <h3 className="text-lg font-bold text-slate-900">
              Register Student Account
            </h3>
            <form onSubmit={handleRegister} className="mt-4 space-y-3">
              <input
                type="text"
                required
                placeholder="Username *"
                value={regUsername}
                onChange={(e) => setRegUsername(e.target.value)}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
              <input
                type="text"
                required
                placeholder="Full Name *"
                value={regFullName}
                onChange={(e) => setRegFullName(e.target.value)}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
              <input
                type="email"
                required
                placeholder="Email *"
                value={regEmail}
                onChange={(e) => setRegEmail(e.target.value)}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="text"
                  required
                  placeholder="Roll Number *"
                  value={regRoll}
                  onChange={(e) => setRegRoll(e.target.value)}
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
                <input
                  type="text"
                  required
                  placeholder="Department *"
                  value={regDept}
                  onChange={(e) => setRegDept(e.target.value)}
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
              <input
                type="password"
                required
                placeholder="Password (min 6 chars) *"
                value={regPassword}
                onChange={(e) => setRegPassword(e.target.value)}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
              {regError && (
                <p className="text-xs text-red-600">{regError}</p>
              )}
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowRegister(false)}
                  className="rounded-lg px-4 py-2 text-sm text-slate-600 hover:bg-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={loading}
                  className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
                >
                  {loading ? 'Creating...' : 'Create Account'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
