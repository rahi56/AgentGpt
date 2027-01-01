import React, { useCallback, useEffect, useState } from 'react';
import { api } from './api/client';
import { useAuth } from './context/AuthContext';
import { ApprovalsPage } from './pages/ApprovalsPage';
import { AuthPage } from './pages/AuthPage';
import { ChatPage } from './pages/ChatPage';
import { DashboardPage } from './pages/DashboardPage';
import { ExecutionsPage } from './pages/ExecutionsPage';
import { SettingsPage } from './pages/SettingsPage';
import { TasksPage } from './pages/TasksPage';

type Page = 'dashboard' | 'chat' | 'tasks' | 'executions' | 'approvals' | 'settings';

export const App: React.FC = () => {
  const { user, loading, logout } = useAuth();
  const [page, setPage] = useState<Page>('chat');
  const [theme, setTheme] = useState<'light' | 'dark'>(
    () => (localStorage.getItem('agentgpt_theme') as 'light' | 'dark') || 'light'
  );
  const [pendingCount, setPendingCount] = useState(0);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('agentgpt_theme', theme);
  }, [theme]);

  const refreshPendingCount = useCallback(() => {
    if (!user) return;
    api
      .listPendingApprovals()
      .then((list) => setPendingCount(list.length))
      .catch(() => setPendingCount(0));
  }, [user]);

  useEffect(() => {
    refreshPendingCount();
  }, [refreshPendingCount]);

  if (loading) {
    return <div className="empty-state">Loading AgentGPT...</div>;
  }

  if (!user) {
    return <AuthPage />;
  }

  const toggleTheme = () => setTheme((prev) => (prev === 'light' ? 'dark' : 'light'));

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-dot" />
          AgentGPT
        </div>

        <button className={`nav-btn ${page === 'chat' ? 'active' : ''}`} onClick={() => setPage('chat')}>
          AI Chat
        </button>
        <button className={`nav-btn ${page === 'dashboard' ? 'active' : ''}`} onClick={() => setPage('dashboard')}>
          Dashboard
        </button>
        <button className={`nav-btn ${page === 'tasks' ? 'active' : ''}`} onClick={() => setPage('tasks')}>
          Tasks
        </button>
        <button className={`nav-btn ${page === 'executions' ? 'active' : ''}`} onClick={() => setPage('executions')}>
          Executions
        </button>
        <button className={`nav-btn ${page === 'approvals' ? 'active' : ''}`} onClick={() => setPage('approvals')}>
          <span>Approvals</span>
          {pendingCount > 0 && <span className="badge badge-warn">{pendingCount}</span>}
        </button>
        <button className={`nav-btn ${page === 'settings' ? 'active' : ''}`} onClick={() => setPage('settings')}>
          Settings & Profile
        </button>

        <div className="sidebar-footer">
          <button className="btn btn-secondary btn-sm" onClick={toggleTheme}>
            {theme === 'light' ? 'Dark mode' : 'Light mode'}
          </button>
          <button className="btn btn-secondary btn-sm" onClick={logout}>
            Sign out ({user.name.split(' ')[0]})
          </button>
        </div>
      </aside>

      <main className="main-content">
        {page === 'dashboard' && <DashboardPage onNavigate={(target) => setPage(target as Page)} />}
        {page === 'chat' && <ChatPage onApprovalChange={refreshPendingCount} />}
        {page === 'tasks' && <TasksPage />}
        {page === 'executions' && <ExecutionsPage />}
        {page === 'approvals' && <ApprovalsPage onChange={refreshPendingCount} />}
        {page === 'settings' && <SettingsPage theme={theme} onToggleTheme={toggleTheme} />}
      </main>
    </div>
  );
};
