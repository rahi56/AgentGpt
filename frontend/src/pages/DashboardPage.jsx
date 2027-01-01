import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { MessageSquare, CheckSquare, Wrench, Calculator, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { toolApi } from '../api/toolApi';
import { conversationApi } from '../api/conversationApi';
import { taskApi } from '../api/taskApi';
import Badge from '../components/common/Badge';
import { SkeletonCard, SkeletonRows } from '../components/common/Skeleton';
import { extractErrorMessage } from '../utils/errorUtils';
import { formatRelativeTime } from '../utils/dateUtils';

export default function DashboardPage() {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [tools, setTools] = useState([]);
  const [recentConversations, setRecentConversations] = useState([]);
  const [recentTasks, setRecentTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([
      toolApi.dashboardSummary(),
      toolApi.list(),
      conversationApi.list(0, 5),
      taskApi.list({ page: 0, size: 5 }),
    ])
      .then(([sum, toolList, convPage, taskPage]) => {
        setSummary(sum);
        setTools(toolList || []);
        setRecentConversations(convPage?.content || []);
        setRecentTasks(taskPage?.content || []);
      })
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  const firstName = user?.name?.split(' ')[0] || 'there';

  return (
    <div className="mx-auto max-w-6xl p-6 lg:p-8 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Welcome back, {firstName}</h1>
          <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
            Live overview of your conversations, tasks, and registered AI tools.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link
            to="/chat"
            className="inline-flex items-center gap-2 rounded-lg bg-zinc-900 dark:bg-zinc-100 px-3.5 py-2 text-sm font-medium text-white dark:text-zinc-900 hover:opacity-90"
          >
            <MessageSquare className="h-4 w-4" />
            New AI Chat
          </Link>
          <Link
            to="/calculator"
            className="inline-flex items-center gap-2 rounded-lg border border-zinc-200 dark:border-zinc-700 bg-white dark:bg-zinc-900 px-3.5 py-2 text-sm font-medium hover:bg-zinc-100 dark:hover:bg-zinc-800"
          >
            <Calculator className="h-4 w-4" />
            Calculator
          </Link>
        </div>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/40 px-4 py-3 text-sm text-red-700 dark:text-red-300">
          {error}
        </div>
      )}

      {/* Stats */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {loading ? (
          <>
            <SkeletonCard />
            <SkeletonCard />
            <SkeletonCard />
            <SkeletonCard />
          </>
        ) : (
          <>
            <StatCard label="Conversations" value={summary?.totalConversations ?? 0} icon={MessageSquare} />
            <StatCard label="Total Tasks" value={summary?.totalTasks ?? 0} icon={CheckSquare} />
            <StatCard label="Available Tools" value={tools.length} icon={Wrench} />
            <StatCard label="Pending Approvals" value={summary?.pendingApprovals ?? 0} icon={CheckSquare} />
          </>
        )}
      </div>

      {/* Recent lists */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <section className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold">Recent Conversations</h2>
            <Link to="/conversations" className="inline-flex items-center gap-1 text-xs font-medium text-zinc-500 hover:text-zinc-900 dark:hover:text-zinc-100">
              View all <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
          {loading ? (
            <SkeletonRows rows={3} />
          ) : recentConversations.length === 0 ? (
            <p className="py-8 text-center text-sm text-zinc-500">No conversations yet.</p>
          ) : (
            <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
              {recentConversations.map((c) => (
                <li key={c.id} className="flex items-center justify-between gap-3 py-2.5">
                  <Link
                    to={`/chat?conversationId=${c.id}`}
                    className="truncate text-sm font-medium hover:underline"
                  >
                    {c.title}
                  </Link>
                  <span className="shrink-0 text-xs text-zinc-500">{formatRelativeTime(c.updatedAt)}</span>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold">Recent Tasks</h2>
            <Link to="/tasks" className="inline-flex items-center gap-1 text-xs font-medium text-zinc-500 hover:text-zinc-900 dark:hover:text-zinc-100">
              Manage <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
          {loading ? (
            <SkeletonRows rows={3} />
          ) : recentTasks.length === 0 ? (
            <p className="py-8 text-center text-sm text-zinc-500">No tasks created yet.</p>
          ) : (
            <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
              {recentTasks.map((t) => (
                <li key={t.id} className="flex items-center justify-between gap-3 py-2.5">
                  <span className="truncate text-sm font-medium">{t.title}</span>
                  <Badge
                    variant={
                      t.status === 'COMPLETED'
                        ? 'success'
                        : t.status === 'IN_PROGRESS'
                          ? 'info'
                          : t.status === 'CANCELLED'
                            ? 'danger'
                            : 'warning'
                    }
                  >
                    {t.status}
                  </Badge>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </div>
  );
}

function StatCard({ label, value, icon: Icon }) {
  return (
    <div className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-5">
      <div className="flex items-center justify-between text-zinc-500 dark:text-zinc-400">
        <span className="text-xs font-medium">{label}</span>
        <Icon className="h-4 w-4" />
      </div>
      <div className="mt-2 text-2xl font-semibold tracking-tight text-zinc-900 dark:text-zinc-100">
        {value}
      </div>
    </div>
  );
}
