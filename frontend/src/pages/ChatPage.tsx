import React, { useEffect, useRef, useState } from 'react';
import { api } from '../api/client';
import { MarkdownText } from '../components/MarkdownText';
import type { ChatMessage, ConversationSummary, PendingApprovalSummary, ToolCallSummary } from '../types';

export const ChatPage: React.FC<{ onApprovalChange: () => void }> = ({ onApprovalChange }) => {
  const [conversations, setConversations] = useState<ConversationSummary[]>([]);
  const [activeId, setActiveId] = useState<number | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [lastToolCalls, setLastToolCalls] = useState<ToolCallSummary[]>([]);
  const [pendingApprovals, setPendingApprovals] = useState<PendingApprovalSummary[]>([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const bottomRef = useRef<HTMLDivElement>(null);

  const loadConversations = async () => {
    try {
      const page = await api.listConversations();
      setConversations(page.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load conversations');
    }
  };

  useEffect(() => {
    loadConversations();
  }, []);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, sending]);

  const selectConversation = async (id: number) => {
    setError(null);
    setLastToolCalls([]);
    setPendingApprovals([]);
    try {
      const detail = await api.getConversation(id);
      setActiveId(detail.id);
      setMessages(detail.messages);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load conversation');
    }
  };

  const startNewChat = () => {
    setActiveId(null);
    setMessages([]);
    setLastToolCalls([]);
    setPendingApprovals([]);
    setError(null);
  };

  const handleDeleteConversation = async (id: number) => {
    try {
      await api.deleteConversation(id);
      if (activeId === id) {
        startNewChat();
      }
      await loadConversations();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to delete conversation');
    }
  };

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || sending) return;

    setInput('');
    setError(null);
    setSending(true);
    setLastToolCalls([]);
    setPendingApprovals([]);

    const tempMsg: ChatMessage = {
      id: Date.now(),
      role: 'USER',
      content: trimmed,
      toolCallId: null,
      toolName: null,
      createdAt: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, tempMsg]);

    try {
      const response = await api.chat(trimmed, activeId);
      setActiveId(response.conversationId);
      setLastToolCalls(response.toolCalls || []);
      setPendingApprovals(response.pendingApprovals || []);
      const detail = await api.getConversation(response.conversationId);
      setMessages(detail.messages);
      await loadConversations();
      if (response.pendingApprovals?.length) {
        onApprovalChange();
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to send message');
    } finally {
      setSending(false);
    }
  };

  const handleApprovalAction = async (id: number, approve: boolean) => {
    try {
      if (approve) {
        await api.approve(id);
      } else {
        await api.reject(id);
      }
      setPendingApprovals((prev) => prev.filter((a) => a.id !== id));
      onApprovalChange();
      if (activeId) {
        const detail = await api.getConversation(activeId);
        setMessages(detail.messages);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to process approval');
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>AI Chat</h1>
        <button className="btn btn-secondary" onClick={startNewChat}>
          + New Conversation
        </button>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <div className="chat-layout">
        <div className="card conv-list">
          <div style={{ fontWeight: 600, fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: 4 }}>
            Conversations
          </div>
          {conversations.length === 0 ? (
            <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>No conversations yet.</div>
          ) : (
            conversations.map((conv) => (
              <div
                key={conv.id}
                className={`conv-item ${activeId === conv.id ? 'active' : ''}`}
                onClick={() => selectConversation(conv.id)}
              >
                <span className="conv-title">{conv.title}</span>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={(e) => {
                    e.stopPropagation();
                    handleDeleteConversation(conv.id);
                  }}
                  aria-label="Delete conversation"
                >
                  ×
                </button>
              </div>
            ))
          )}
        </div>

        <div className="card chat-panel">
          <div className="chat-messages">
            {messages.length === 0 && !sending && (
              <div className="empty-state">
                <p style={{ fontWeight: 600, marginBottom: 6 }}>Ask AgentGPT to get things done</p>
                <p style={{ fontSize: '0.9rem' }}>
                  Try: "Create a high-priority task to learn Docker tomorrow" or "What is the weather in London?"
                </p>
              </div>
            )}

            {messages
              .filter((m) => m.role !== 'SYSTEM' && (m.content || m.role === 'TOOL'))
              .map((msg) => {
                if (msg.role === 'TOOL') {
                  return (
                    <div key={msg.id} className="msg-bubble msg-tool">
                      <strong>Tool: {msg.toolName || 'unknown'}</strong>
                      <div className="mono" style={{ marginTop: 4 }}>
                        {msg.content && msg.content.length > 260
                          ? `${msg.content.slice(0, 260)}...`
                          : msg.content}
                      </div>
                    </div>
                  );
                }
                return (
                  <div
                    key={msg.id}
                    className={`msg-bubble ${msg.role === 'USER' ? 'msg-user' : 'msg-assistant'}`}
                  >
                    <MarkdownText content={msg.content || ''} />
                  </div>
                );
              })}

            {lastToolCalls.length > 0 && (
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {lastToolCalls.map((tc, idx) => (
                  <span
                    key={idx}
                    className={`badge ${
                      tc.status === 'SUCCESS'
                        ? 'badge-success'
                        : tc.status === 'REQUIRES_APPROVAL'
                          ? 'badge-warn'
                          : 'badge-danger'
                    }`}
                  >
                    {tc.toolName}: {tc.status}
                  </span>
                ))}
              </div>
            )}

            {pendingApprovals.map((approval) => (
              <div key={approval.id} className="card approval-card">
                <div style={{ fontWeight: 600, marginBottom: 4 }}>
                  Approval Required: <span className="mono">{approval.toolName}</span>
                </div>
                <p style={{ margin: '0 0 10px', fontSize: '0.9rem' }}>{approval.reason}</p>
                <div style={{ display: 'flex', gap: 8 }}>
                  <button
                    className="btn btn-success btn-sm"
                    onClick={() => handleApprovalAction(approval.id, true)}
                  >
                    Approve & Execute
                  </button>
                  <button
                    className="btn btn-danger btn-sm"
                    onClick={() => handleApprovalAction(approval.id, false)}
                  >
                    Reject
                  </button>
                </div>
              </div>
            ))}

            {sending && (
              <div className="msg-bubble msg-assistant" style={{ color: 'var(--text-muted)' }}>
                Agent is thinking and checking tools...
              </div>
            )}
            <div ref={bottomRef} />
          </div>

          <form className="chat-composer" onSubmit={handleSend}>
            <input
              className="input"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Message AgentGPT..."
              disabled={sending}
            />
            <button className="btn btn-primary" type="submit" disabled={sending || !input.trim()}>
              Send
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};
