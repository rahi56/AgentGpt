import { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Send, Plus, Copy, Check, Trash2, Wrench, Bot, User, ShieldAlert } from 'lucide-react';
import { agentApi } from '../api/agentApi';
import { conversationApi } from '../api/conversationApi';
import { toolApi } from '../api/toolApi';
import MarkdownMessage from '../components/chat/MarkdownMessage';
import Badge from '../components/common/Badge';
import ConfirmDialog from '../components/common/ConfirmDialog';
import { useToast } from '../hooks/useToast';
import { extractErrorMessage } from '../utils/errorUtils';

export default function ChatPage() {
  const toast = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const initialId = searchParams.get('conversationId');

  const [conversations, setConversations] = useState([]);
  const [activeId, setActiveId] = useState(initialId ? Number(initialId) : null);
  const [messages, setMessages] = useState([]);
  const [lastToolCalls, setLastToolCalls] = useState([]);
  const [pendingApprovals, setPendingApprovals] = useState([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const [copiedId, setCopiedId] = useState(null);
  const [confirmClearOpen, setConfirmClearOpen] = useState(false);
  const bottomRef = useRef(null);

  const loadConversations = async () => {
    try {
      const page = await conversationApi.list(0, 30);
      setConversations(page?.content || []);
    } catch {
      // Non-fatal sidebar fetch error.
    }
  };

  const loadConversation = async (id) => {
    try {
      const detail = await conversationApi.getById(id);
      setActiveId(detail.id);
      setMessages(detail.messages || []);
      setLastToolCalls([]);
      setPendingApprovals([]);
      setError('');
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load conversation.'));
    }
  };

  useEffect(() => {
    loadConversations();
    if (initialId) {
      loadConversation(Number(initialId));
    }
  }, []);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, sending]);

  const startNewConversation = () => {
    setActiveId(null);
    setMessages([]);
    setLastToolCalls([]);
    setPendingApprovals([]);
    setError('');
    setSearchParams({});
  };

  const handleClearConfirm = async () => {
    setConfirmClearOpen(false);
    if (!activeId) {
      startNewConversation();
      return;
    }
    try {
      await conversationApi.remove(activeId);
      toast.success('Conversation deleted.');
      startNewConversation();
      await loadConversations();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to delete conversation.'));
    }
  };

  const handleCopy = async (id, text) => {
    await navigator.clipboard.writeText(text || '');
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 1600);
  };

  const handleSend = async () => {
    const trimmed = input.trim();
    if (!trimmed || sending) return;

    setInput('');
    setError('');
    setSending(true);
    setLastToolCalls([]);
    setPendingApprovals([]);

    const optimisticMsg = {
      id: `tmp-${Date.now()}`,
      role: 'USER',
      content: trimmed,
      createdAt: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, optimisticMsg]);

    try {
      const res = await agentApi.chat({ message: trimmed, conversationId: activeId });
      setActiveId(res.conversationId);
      setSearchParams({ conversationId: String(res.conversationId) });
      setLastToolCalls(res.toolCalls || []);
      setPendingApprovals(res.pendingApprovals || []);

      const detail = await conversationApi.getById(res.conversationId);
      setMessages(detail.messages || []);
      await loadConversations();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to get response from AgentGPT.'));
    } finally {
      setSending(false);
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const handleApproval = async (id, approve) => {
    try {
      if (approve) {
        await toolApi.approve(id);
        toast.success('Action approved and executed.');
      } else {
        await toolApi.reject(id);
        toast.info('Action rejected.');
      }
      setPendingApprovals((prev) => prev.filter((a) => a.id !== id));
      if (activeId) {
        const detail = await conversationApi.getById(activeId);
        setMessages(detail.messages || []);
      }
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="flex h-full overflow-hidden">
      {/* Conversation sidebar (desktop) */}
      <div className="hidden md:flex w-64 shrink-0 flex-col border-r border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900">
        <div className="p-3 border-b border-zinc-200 dark:border-zinc-800">
          <button
            onClick={startNewConversation}
            className="flex w-full items-center justify-center gap-2 rounded-lg border border-zinc-200 dark:border-zinc-700 px-3 py-2 text-sm font-medium hover:bg-zinc-100 dark:hover:bg-zinc-800 transition-colors"
          >
            <Plus className="h-4 w-4" />
            New chat
          </button>
        </div>
        <div className="flex-1 overflow-y-auto p-2 space-y-1 scrollbar-thin">
          {conversations.length === 0 ? (
            <p className="p-3 text-xs text-zinc-500">No conversations yet.</p>
          ) : (
            conversations.map((c) => (
              <button
                key={c.id}
                onClick={() => {
                  loadConversation(c.id);
                  setSearchParams({ conversationId: String(c.id) });
                }}
                className={`w-full truncate rounded-lg px-3 py-2 text-left text-xs font-medium transition-colors ${
                  activeId === c.id
                    ? 'bg-zinc-100 dark:bg-zinc-800 text-zinc-900 dark:text-zinc-100'
                    : 'text-zinc-600 dark:text-zinc-400 hover:bg-zinc-50 dark:hover:bg-zinc-800/50'
                }`}
              >
                {c.title}
              </button>
            ))
          )}
        </div>
      </div>

      {/* Main chat pane */}
      <div className="flex flex-1 flex-col min-w-0">
        <div className="flex h-14 items-center justify-between border-b border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 px-4">
          <div className="flex items-center gap-2 min-w-0">
            <Bot className="h-4 w-4 shrink-0 text-zinc-500" />
            <span className="truncate text-sm font-semibold">
              {activeId ? `Conversation #${activeId}` : 'New AI Conversation'}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <button
              onClick={startNewConversation}
              className="md:hidden rounded-lg border border-zinc-200 dark:border-zinc-700 p-1.5 text-zinc-600 dark:text-zinc-300"
              aria-label="New conversation"
            >
              <Plus className="h-4 w-4" />
            </button>
            {(activeId || messages.length > 0) && (
              <button
                onClick={() => setConfirmClearOpen(true)}
                className="inline-flex items-center gap-1 rounded-lg border border-zinc-200 dark:border-zinc-700 px-2.5 py-1.5 text-xs font-medium text-zinc-600 dark:text-zinc-300 hover:text-red-600 dark:hover:text-red-400 hover:border-red-200 dark:hover:border-red-900"
              >
                <Trash2 className="h-3.5 w-3.5" />
                Clear
              </button>
            )}
          </div>
        </div>

        {/* Messages */}
        <div className="flex-1 overflow-y-auto px-4 py-6 scrollbar-thin">
          <div className="mx-auto max-w-3xl space-y-5">
            {messages.length === 0 && !sending && (
              <div className="py-16 text-center">
                <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-zinc-900 dark:bg-zinc-100 text-white dark:text-zinc-900">
                  <Bot className="h-6 w-6" />
                </div>
                <h2 className="text-lg font-semibold">How can I help today?</h2>
                <p className="mt-1 text-sm text-zinc-500">
                  Ask questions, manage tasks, run exact calculations, check weather, or create notes and reminders.
                </p>
                <div className="mt-5 flex flex-wrap justify-center gap-2">
                  {[
                    'What is 25% of 800?',
                    'Create a high-priority task to learn Docker tomorrow',
                    'Show me all my tasks',
                    'What is the weather in Dhaka?',
                  ].map((prompt) => (
                    <button
                      key={prompt}
                      onClick={() => setInput(prompt)}
                      className="rounded-full border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 px-3.5 py-1.5 text-xs text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800"
                    >
                      {prompt}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {messages
              .filter((m) => m.role !== 'SYSTEM' && (m.content || m.role === 'TOOL'))
              .map((msg) => {
                if (msg.role === 'TOOL') {
                  return (
                    <div
                      key={msg.id}
                      className="flex items-start gap-2.5 rounded-lg border border-zinc-200 dark:border-zinc-800 bg-zinc-100/70 dark:bg-zinc-900/60 px-3.5 py-2.5 text-xs"
                    >
                      <Wrench className="h-3.5 w-3.5 mt-0.5 shrink-0 text-zinc-500" />
                      <div className="min-w-0 flex-1">
                        <span className="font-mono font-semibold text-zinc-700 dark:text-zinc-300">
                          {msg.toolName || 'tool'}
                        </span>
                        <p className="mt-1 font-mono text-[11px] text-zinc-500 break-all">
                          {msg.content && msg.content.length > 320
                            ? `${msg.content.slice(0, 320)}…`
                            : msg.content}
                        </p>
                      </div>
                    </div>
                  );
                }

                const isUser = msg.role === 'USER';
                return (
                  <div key={msg.id} className={`flex gap-3 ${isUser ? 'justify-end' : 'justify-start'}`}>
                    {!isUser && (
                      <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-zinc-900 dark:bg-zinc-100 text-white dark:text-zinc-900 mt-0.5">
                        <Bot className="h-3.5 w-3.5" />
                      </div>
                    )}
                    <div
                      className={`group relative max-w-[85%] rounded-2xl px-4 py-3 ${
                        isUser
                          ? 'bg-zinc-900 text-white dark:bg-zinc-100 dark:text-zinc-900'
                          : 'border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 text-zinc-900 dark:text-zinc-100'
                      }`}
                    >
                      <MarkdownMessage content={msg.content || ''} />
                      {!isUser && msg.content && (
                        <button
                          onClick={() => handleCopy(msg.id, msg.content)}
                          className="mt-2 inline-flex items-center gap-1 text-[11px] text-zinc-400 hover:text-zinc-700 dark:hover:text-zinc-200"
                        >
                          {copiedId === msg.id ? (
                            <Check className="h-3 w-3 text-emerald-500" />
                          ) : (
                            <Copy className="h-3 w-3" />
                          )}
                          {copiedId === msg.id ? 'Copied' : 'Copy'}
                        </button>
                      )}
                    </div>
                    {isUser && (
                      <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg border border-zinc-200 dark:border-zinc-700 bg-white dark:bg-zinc-900 mt-0.5">
                        <User className="h-3.5 w-3.5 text-zinc-600 dark:text-zinc-300" />
                      </div>
                    )}
                  </div>
                );
              })}

            {/* Verified tool call metadata returned by backend */}
            {lastToolCalls.length > 0 && (
              <div className="flex flex-wrap items-center gap-2 pt-1">
                <span className="text-xs text-zinc-500">Tools executed:</span>
                {lastToolCalls.map((tc, i) => (
                  <Badge
                    key={i}
                    variant={
                      tc.status === 'SUCCESS'
                        ? 'success'
                        : tc.status === 'REQUIRES_APPROVAL'
                          ? 'warning'
                          : 'danger'
                    }
                  >
                    <Wrench className="h-3 w-3 mr-1" />
                    {tc.toolName}: {tc.status}
                  </Badge>
                ))}
              </div>
            )}

            {/* Approval cards */}
            {pendingApprovals.map((a) => (
              <div
                key={a.id}
                className="rounded-xl border border-amber-300 dark:border-amber-800 bg-amber-50 dark:bg-amber-950/30 p-4"
              >
                <div className="flex items-center gap-2 text-sm font-semibold text-amber-800 dark:text-amber-300">
                  <ShieldAlert className="h-4 w-4" />
                  Approval required for <span className="font-mono">{a.toolName}</span>
                </div>
                <p className="mt-1 text-sm text-amber-700 dark:text-amber-200/90">{a.reason}</p>
                <div className="mt-3 flex gap-2">
                  <button
                    onClick={() => handleApproval(a.id, true)}
                    className="rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-emerald-700"
                  >
                    Approve & Execute
                  </button>
                  <button
                    onClick={() => handleApproval(a.id, false)}
                    className="rounded-lg bg-red-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-red-700"
                  >
                    Reject
                  </button>
                </div>
              </div>
            ))}

            {sending && (
              <div className="flex items-center gap-2.5 text-sm text-zinc-500">
                <div className="h-4 w-4 rounded-full border-2 border-zinc-300 border-t-zinc-900 dark:border-zinc-700 dark:border-t-zinc-100 animate-spin" />
                Waiting for AgentGPT response...
              </div>
            )}

            {error && (
              <div className="rounded-lg border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/40 px-4 py-3 text-sm text-red-700 dark:text-red-300">
                {error}
              </div>
            )}
            <div ref={bottomRef} />
          </div>
        </div>

        {/* Composer */}
        <div className="border-t border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-4">
          <div className="mx-auto flex max-w-3xl items-end gap-2">
            <textarea
              rows={1}
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKeyDown}
              disabled={sending}
              placeholder="Message AgentGPT... (Enter to send, Shift+Enter for newline)"
              className="flex-1 resize-none rounded-xl border border-zinc-200 dark:border-zinc-700 bg-zinc-50 dark:bg-zinc-950 px-3.5 py-2.5 text-sm outline-none focus:border-zinc-900 dark:focus:border-zinc-300 max-h-40"
            />
            <button
              onClick={handleSend}
              disabled={sending || !input.trim()}
              aria-label="Send message"
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-zinc-900 dark:bg-zinc-100 text-white dark:text-zinc-900 hover:opacity-90 disabled:opacity-40 transition-opacity"
            >
              <Send className="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>

      <ConfirmDialog
        open={confirmClearOpen}
        title={activeId ? 'Delete conversation?' : 'Clear draft?'}
        description={
          activeId
            ? 'This will permanently delete this conversation and its messages.'
            : 'This will clear the current chat screen.'
        }
        confirmLabel={activeId ? 'Delete' : 'Clear'}
        onConfirm={handleClearConfirm}
        onCancel={() => setConfirmClearOpen(false)}
      />
    </div>
  );
}
