import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { History, Trash2, MessageSquare } from 'lucide-react';
import { conversationApi } from '../api/conversationApi';
import ConfirmDialog from '../components/common/ConfirmDialog';
import EmptyState from '../components/common/EmptyState';
import { SkeletonRows } from '../components/common/Skeleton';
import { useToast } from '../hooks/useToast';
import { extractErrorMessage } from '../utils/errorUtils';
import { formatDateTime } from '../utils/dateUtils';

export default function ConversationsPage() {
  const toast = useToast();
  const [conversations, setConversations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [deleteTarget, setDeleteTarget] = useState(null);

  const load = () => {
    setLoading(true);
    conversationApi
      .list(0, 50)
      .then((page) => setConversations(page?.content || []))
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const confirmDelete = async () => {
    const id = deleteTarget;
    setDeleteTarget(null);
    if (!id) return;
    try {
      await conversationApi.remove(id);
      toast.success('Conversation deleted.');
      load();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-5xl p-6 lg:p-8 space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Conversation History</h1>
          <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
            Browse, reopen, or delete past AI conversations.
          </p>
        </div>
        <Link
          to="/chat"
          className="inline-flex items-center gap-2 rounded-lg bg-zinc-900 dark:bg-zinc-100 px-3.5 py-2 text-sm font-medium text-white dark:text-zinc-900"
        >
          <MessageSquare className="h-4 w-4" />
          New Chat
        </Link>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/40 px-4 py-3 text-sm text-red-700 dark:text-red-300">
          {error}
        </div>
      )}

      {loading ? (
        <SkeletonRows rows={5} />
      ) : conversations.length === 0 ? (
        <EmptyState
          icon={History}
          title="No conversations yet"
          description="Start a chat with AgentGPT and it will appear here."
        />
      ) : (
        <div className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 divide-y divide-zinc-100 dark:divide-zinc-800">
          {conversations.map((conv) => (
            <div key={conv.id} className="flex items-center justify-between gap-4 p-4">
              <div className="min-w-0 flex-1">
                <Link
                  to={`/chat?conversationId=${conv.id}`}
                  className="block truncate text-sm font-semibold hover:underline"
                >
                  {conv.title}
                </Link>
                <p className="mt-0.5 text-xs text-zinc-500">
                  Last updated: {formatDateTime(conv.updatedAt)}
                </p>
              </div>
              <button
                onClick={() => setDeleteTarget(conv.id)}
                className="rounded-lg border border-zinc-200 dark:border-zinc-700 p-2 text-zinc-500 hover:text-red-600 hover:border-red-200 dark:hover:border-red-900"
                aria-label="Delete conversation"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>
          ))}
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete conversation?"
        description="This permanently removes all messages in this conversation."
        confirmLabel="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
