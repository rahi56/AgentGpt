import React, { useCallback, useEffect, useState } from 'react';
import { api } from '../api/client';
import type { ApprovalRequest } from '../types';

export const ApprovalsPage: React.FC<{ onChange: () => void }> = ({ onChange }) => {
  const [approvals, setApprovals] = useState<ApprovalRequest[]>([]);
  const [notes, setNotes] = useState<Record<number, string>>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadApprovals = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const list = await api.listPendingApprovals();
      setApprovals(list);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load pending approvals');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadApprovals();
  }, [loadApprovals]);

  const handleDecision = async (id: number, approve: boolean) => {
    try {
      if (approve) {
        await api.approve(id, notes[id]);
      } else {
        await api.reject(id, notes[id]);
      }
      await loadApprovals();
      onChange();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to process approval');
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Pending Approvals</h1>
        <button className="btn btn-secondary" onClick={loadApprovals}>
          Refresh
        </button>
      </div>

      {error && <div className="error-banner">{error}</div>}

      {loading ? (
        <div className="empty-state">Loading approvals...</div>
      ) : approvals.length === 0 ? (
        <div className="card empty-state">No actions are currently waiting for your approval.</div>
      ) : (
        approvals.map((item) => (
          <div key={item.id} className="card approval-card">
            <div className="page-header" style={{ marginBottom: 8 }}>
              <div>
                <strong>#{item.id}</strong> — <span className="mono">{item.toolName}</span>
              </div>
              <span className="badge badge-warn">{item.status}</span>
            </div>
            {item.reason && <p style={{ margin: '0 0 8px' }}>{item.reason}</p>}
            <div className="mono" style={{ background: 'var(--surface-alt)', padding: 10, borderRadius: 8, marginBottom: 10 }}>
              {item.inputArgumentsJson}
            </div>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)', marginBottom: 10 }}>
              Expires at: {new Date(item.expiresAt).toLocaleString()}
            </div>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
              <input
                className="input"
                style={{ maxWidth: 320 }}
                placeholder="Optional decision note"
                value={notes[item.id] || ''}
                onChange={(e) => setNotes((prev) => ({ ...prev, [item.id]: e.target.value }))}
              />
              <button className="btn btn-success" onClick={() => handleDecision(item.id, true)}>
                Approve
              </button>
              <button className="btn btn-danger" onClick={() => handleDecision(item.id, false)}>
                Reject
              </button>
            </div>
          </div>
        ))
      )}
    </div>
  );
};
