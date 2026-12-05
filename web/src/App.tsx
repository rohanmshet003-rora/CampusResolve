import { useState } from 'react';
import { AdminDashboard } from './components/AdminDashboard';
import { LoginPage } from './components/LoginPage';
import { StudentDashboard } from './components/StudentDashboard';
import { isFirebaseConfigured } from './firebase';
import { logoutUser } from './services/authService';
import { UserProfile } from './types';

export function App() {
  const [user, setUser] = useState<UserProfile | null>(null);

  if (!isFirebaseConfigured) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 p-6">
        <div className="max-w-md rounded-2xl border border-amber-200 bg-white p-6 shadow-sm">
          <h1 className="text-lg font-bold text-slate-900">
            Firebase Configuration Missing
          </h1>
          <p className="mt-2 text-sm text-slate-600">
            Set <code>VITE_FIREBASE_API_KEY</code>,{' '}
            <code>VITE_FIREBASE_AUTH_DOMAIN</code>,{' '}
            <code>VITE_FIREBASE_PROJECT_ID</code>, and{' '}
            <code>VITE_FIREBASE_APP_ID</code> in <code>web/.env.local</code> or
            Vercel Environment Variables.
          </p>
        </div>
      </div>
    );
  }

  const handleLogout = async () => {
    await logoutUser();
    setUser(null);
  };

  if (!user) {
    return <LoginPage onLoginSuccess={setUser} />;
  }

  if (user.role === 'ADMIN') {
    return <AdminDashboard user={user} onLogout={handleLogout} />;
  }

  return <StudentDashboard user={user} onLogout={handleLogout} />;
}

export default App;
