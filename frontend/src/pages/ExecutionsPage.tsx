import React, { useEffect, useState } from 'react';
import { api } from '../api/client';
import type { ToolExecution } from '../types';

export const ExecutionsPage: React.FC = () => {
  const [executions, setExecutions] = useState<ToolExecution[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .listExecutions()
      .then((page) => setExecutions(page.content))
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load executions'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div>
      <div className="page-header">
        <h1>Tool Execution History</h1>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <div className="card">
        {loading ? (
          <div className="empty-state">Loading execution history...</div>
        ) : executions.length === 0 ? (
          <div className="empty-state">No tool executions recorded yet.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Tool</th>
                  <th>Status</th>
                  <th>Input</th>
                  <th>Result / Error</th>
                  <th>Duration</th>
                  <th>Started</th>
                </tr>
              </thead>
              <tbody>
                {executions.map((exec) => (
                  <tr key={exec.id}>
                    <td>#{exec.id}</td>
                    <td className="mono">{exec.toolName}</td>
                    <td>
                      <span
                        className={`badge ${
                          exec.status === 'SUCCESS'
                            ? 'badge-success'
                            : exec.status === 'REQUIRES_APPROVAL'
                              ? 'badge-warn'
                              : exec.status === 'FAILED' || exec.status === 'REJECTED'
                                ? 'badge-danger'
                                : 'badge-neutral'
                        }`}
                      >
                        {exec.status}
                      </span>
                    </td>
                    <td className="mono" style={{ maxWidth: 220 }}>
                      {exec.inputParameters || '—'}
                    </td>
                    <td className="mono" style={{ maxWidth: 260 }}>
                      {exec.errorMessage || (exec.outputResult ? exec.outputResult.slice(0, 180) : '—')}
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
