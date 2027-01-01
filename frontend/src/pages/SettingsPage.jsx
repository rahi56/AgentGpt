import { useNavigate } from 'react-router-dom';
import { Moon, Sun, LogOut } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import Badge from '../components/common/Badge';
import { formatDateTime } from '../utils/dateUtils';

export default function SettingsPage() {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <div className="mx-auto max-w-3xl p-6 lg:p-8 space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Settings</h1>
        <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
          Manage your profile, appearance, and active session.
        </p>
      </div>

      <section className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-6 space-y-4">
        <h2 className="text-sm font-semibold">Profile & Account</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm">
          <div>
            <p className="text-xs text-zinc-500">Full name</p>
            <p className="mt-0.5 font-medium">{user?.name}</p>
          </div>
          <div>
            <p className="text-xs text-zinc-500">Email</p>
            <p className="mt-0.5 font-medium">{user?.email}</p>
          </div>
          <div>
            <p className="text-xs text-zinc-500">Role</p>
            <div className="mt-1">
              <Badge variant="info">{user?.role}</Badge>
            </div>
          </div>
          <div>
            <p className="text-xs text-zinc-500">Member since</p>
            <p className="mt-0.5 font-medium">{formatDateTime(user?.createdAt)}</p>
          </div>
        </div>
      </section>

      <section className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-6 flex items-center justify-between gap-4">
        <div>
          <h2 className="text-sm font-semibold">Appearance</h2>
          <p className="mt-0.5 text-xs text-zinc-500">
            Current theme: <span className="font-medium capitalize">{theme}</span>
          </p>
        </div>
        <button
          onClick={toggleTheme}
          className="inline-flex items-center gap-2 rounded-lg border border-zinc-200 dark:border-zinc-700 px-3.5 py-2 text-sm font-medium hover:bg-zinc-100 dark:hover:bg-zinc-800"
        >
          {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
          Switch to {theme === 'dark' ? 'Light' : 'Dark'}
        </button>
      </section>

      <section className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-6 flex items-center justify-between gap-4">
        <div>
          <h2 className="text-sm font-semibold">Session</h2>
          <p className="mt-0.5 text-xs text-zinc-500">
            Sign out and revoke your active JWT access token on the server.
          </p>
        </div>
        <button
          onClick={handleLogout}
          className="inline-flex items-center gap-2 rounded-lg bg-red-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-red-700"
        >
          <LogOut className="h-4 w-4" />
          Sign out
        </button>
      </section>
    </div>
  );
}
