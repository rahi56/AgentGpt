import { useCallback, useEffect, useState } from 'react';
import { ShieldAlert } from 'lucide-react';
import { toolApi } from '../api/toolApi';
import Badge from '../components/common/Badge';
import EmptyState from '../components/common/EmptyState';
import { SkeletonRows } from '../components/common/Skeleton';
import { useToast } from '../hooks/useToast';
import { extractErrorMessage } from '../utils/errorUtils';
import { formatDateTime } from '../utils/dateUtils';

export default function ApprovalsPage() {
  const toast = useToast();
  const [approvals, setApprovals] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const list = await toolApi.listPendingApprovals();
      setApprovals(list || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleDecision = async (id, approve) => {
    try {
      if (approve) {
        await toolApi.approve(id);
        toast.success('Approved and executed.');
      } else {
        await toolApi.reject(id);
        toast.info('Approval rejected.');
      }
      await load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-4xl p-6 lg:p-8 space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Pending Approvals</h1>
        <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
          Review and authorize sensitive AI actions before they execute.
        </p>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/40 px-4 py-3 text-sm text-red-700 dark:text-red-300">
          {error}
        </div>
      )}

      {loading ? (
        <SkeletonRows rows={3} />
      ) : approvals.length === 0 ? (
        <EmptyState
          icon={ShieldAlert}
          title="No pending approvals"
          description="Actions requiring your explicit confirmation (such as sending emails) will appear here."
        />
      ) : (
        <div className="space-y-4">
          {approvals.map((item) => (
            <div
              key={item.id}
              className="rounded-xl border border-amber-300 dark:border-amber-800 bg-white dark:bg-zinc-900 p-5"
            >
              <div className="flex items-center justify-between gap-2">
                <span className="font-mono text-sm font-semibold">{item.toolName}</span>
                <Badge variant="warning">{item.status}</Badge>
              </div>
              {item.reason && <p className="mt-2 text-sm text-zinc-700 dark:text-zinc-300">{item.reason}</p>}
              <pre className="mt-3 overflow-x-auto rounded-lg bg-zinc-100 dark:bg-zinc-950 p-3 font-mono text-xs text-zinc-700 dark:text-zinc-300">
                {item.inputArgumentsJson}
              </pre>
              <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                <span className="text-xs text-zinc-500">Expires: {formatDateTime(item.expiresAt)}</span>
                <div className="flex gap-2">
                  <button
                    onClick={() => handleDecision(item.id, true)}
                    className="rounded-lg bg-emerald-600 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-emerald-700"
                  >
                    Approve & Execute
                  </button>
                  <button
                    onClick={() => handleDecision(item.id, false)}
                    className="rounded-lg bg-red-600 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-red-700"
                  >
                    Reject
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
