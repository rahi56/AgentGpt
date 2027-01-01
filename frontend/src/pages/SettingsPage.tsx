import React, { useEffect, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { ToolDescriptor } from '../types';

export const SettingsPage: React.FC<{ theme: 'light' | 'dark'; onToggleTheme: () => void }> = ({
  theme,
  onToggleTheme,
}) => {
  const { user } = useAuth();
  const [tools, setTools] = useState<ToolDescriptor[]>([]);

  useEffect(() => {
    api.listTools().then(setTools).catch(() => setTools([]));
  }, []);

  return (
    <div>
      <div className="page-header">
        <h1>Settings & Profile</h1>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <h2 style={{ marginTop: 0, fontSize: '1.1rem' }}>User Profile</h2>
        <p><strong>Name:</strong> {user?.name}</p>
        <p><strong>Email:</strong> {user?.email}</p>
        <p><strong>Role:</strong> <span className="badge badge-neutral">{user?.role}</span></p>
        <p><strong>Member since:</strong> {user?.createdAt ? new Date(user.createdAt).toLocaleDateString() : '—'}</p>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <h2 style={{ marginTop: 0, fontSize: '1.1rem' }}>Appearance</h2>
        <button className="btn btn-secondary" onClick={onToggleTheme}>
          Switch to {theme === 'light' ? 'Dark' : 'Light'} Mode
        </button>
      </div>

      <div className="card">
        <h2 style={{ marginTop: 0, fontSize: '1.1rem' }}>Registered AI Tools ({tools.length})</h2>
        {tools.length === 0 ? (
          <div className="empty-state">No tools loaded.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Description</th>
                </tr>
              </thead>
              <tbody>
                {tools.map((tool) => (
                  <tr key={tool.name}>
                    <td className="mono">{tool.name}</td>
                    <td>{tool.description}</td>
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
