import { useEffect, useState } from 'react';
import { Activity } from 'lucide-react';
import { toolApi } from '../api/toolApi';
import Badge from '../components/common/Badge';
import EmptyState from '../components/common/EmptyState';
import { SkeletonRows } from '../components/common/Skeleton';
import { extractErrorMessage } from '../utils/errorUtils';
import { formatDateTime } from '../utils/dateUtils';

export default function ExecutionsPage() {
  const [executions, setExecutions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    toolApi
      .listExecutions(0, 50)
      .then((page) => setExecutions(page?.content || []))
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="mx-auto max-w-6xl p-6 lg:p-8 space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Execution History</h1>
        <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
          Audit log of tool invocations executed by AgentGPT.
        </p>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/40 px-4 py-3 text-sm text-red-700 dark:text-red-300">
          {error}
        </div>
      )}

      {loading ? (
        <SkeletonRows rows={5} />
      ) : executions.length === 0 ? (
        <EmptyState
          icon={Activity}
          title="No executions yet"
          description="Tool calls triggered via AI Chat will be logged here."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-zinc-200 dark:border-zinc-800 text-xs text-zinc-500">
              <tr>
                <th className="px-4 py-3 font-medium">Tool</th>
                <th className="px-4 py-3 font-medium">Status</th>
                <th className="px-4 py-3 font-medium">Duration</th>
                <th className="px-4 py-3 font-medium">Started</th>
                <th className="px-4 py-3 font-medium">Error / Note</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
              {executions.map((exec) => (
                <tr key={exec.id}>
                  <td className="px-4 py-3 font-mono text-xs font-medium">{exec.toolName}</td>
                  <td className="px-4 py-3">
                    <Badge
                      variant={
                        exec.status === 'SUCCESS'
                          ? 'success'
                          : exec.status === 'REQUIRES_APPROVAL'
                            ? 'warning'
                            : exec.status === 'FAILED' || exec.status === 'REJECTED'
                              ? 'danger'
                              : 'neutral'
                      }
                    >
                      {exec.status}
                    </Badge>
                  </td>
                  <td className="px-4 py-3 text-xs text-zinc-500">
                    {exec.durationMs != null ? `${exec.durationMs} ms` : '—'}
                  </td>
                  <td className="px-4 py-3 text-xs text-zinc-500">{formatDateTime(exec.startedAt)}</td>
                  <td className="px-4 py-3 text-xs text-zinc-500 max-w-xs truncate">
                    {exec.errorMessage || '—'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
