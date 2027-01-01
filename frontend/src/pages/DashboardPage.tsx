import React, { useEffect, useState } from 'react';
import { api } from '../api/client';
import type { DashboardSummary } from '../types';

export const DashboardPage: React.FC<{ onNavigate: (page: string) => void }> = ({ onNavigate }) => {
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .dashboardSummary()
      .then(setSummary)
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="empty-state">Loading dashboard...</div>;
  if (error) return <div className="error-banner">{error}</div>;
  if (!summary) return null;

  return (
    <div>
      <div className="page-header">
        <h1>Dashboard</h1>
        <button className="btn btn-primary" onClick={() => onNavigate('chat')}>
          New AI Chat
        </button>
      </div>

      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-label">Conversations</div>
          <div className="stat-value">{summary.totalConversations}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Total Tasks</div>
          <div className="stat-value">{summary.totalTasks}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Completed Tasks</div>
          <div className="stat-value">{summary.completedTasks}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Pending Tasks</div>
          <div className="stat-value">{summary.pendingTasks}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Pending Approvals</div>
          <div className="stat-value">{summary.pendingApprovals}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Tool Executions</div>
          <div className="stat-value">{summary.totalExecutions}</div>
        </div>
      </div>

      <div className="card">
        <div className="page-header" style={{ marginBottom: 12 }}>
          <h2 style={{ margin: 0, fontSize: '1.1rem' }}>Recent Tool Executions</h2>
          <button className="btn btn-secondary btn-sm" onClick={() => onNavigate('executions')}>
            View all
          </button>
        </div>
        {summary.recentExecutions.length === 0 ? (
          <div className="empty-state">No tool executions yet. Start a conversation with AgentGPT!</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Tool</th>
                  <th>Status</th>
                  <th>Duration</th>
                  <th>Time</th>
                </tr>
              </thead>
              <tbody>
                {summary.recentExecutions.map((exec) => (
                  <tr key={exec.id}>
                    <td className="mono">{exec.toolName}</td>
                    <td>
                      <span className={`badge ${statusBadge(exec.status)}`}>{exec.status}</span>
                    </td>
                    <td>{exec.durationMs != null ? `${exec.durationMs} ms` : '—'}</td>
                    <td>{new Date(exec.startedAt).toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};

function statusBadge(status: string): string {
  if (status === 'SUCCESS') return 'badge-success';
  if (status === 'FAILED' || status === 'REJECTED') return 'badge-danger';
  if (status === 'REQUIRES_APPROVAL') return 'badge-warn';
  return 'badge-neutral';
}
