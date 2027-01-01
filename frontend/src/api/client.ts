import type {
  AgentChatResponse,
  ApiResponse,
  ApprovalRequest,
  AuthResponse,
  ConversationDetail,
  ConversationSummary,
  DashboardSummary,
  PageResponse,
  Task,
  TaskPriority,
  TaskStatus,
  ToolDescriptor,
  ToolExecution,
  User,
} from '../types';

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '';
const TOKEN_KEY = 'agentgpt_token';

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...((options.headers as Record<string, string>) || {}),
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  if (res.status === 204) {
    return undefined as T;
  }

  const payload = await res.json().catch(() => null);
  if (!res.ok) {
    const message = payload?.message || `Request failed (${res.status})`;
    throw new Error(message);
  }
  return payload as T;
}

export const api = {
  // Auth
  async register(name: string, email: string, password: string): Promise<AuthResponse> {
    const res = await request<ApiResponse<AuthResponse>>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({ name, email, password }),
    });
    return res.data;
  },
  async login(email: string, password: string): Promise<AuthResponse> {
    const res = await request<ApiResponse<AuthResponse>>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    return res.data;
  },
  async logout(): Promise<void> {
    await request<ApiResponse<void>>('/api/auth/logout', { method: 'POST' });
  },
  async me(): Promise<User> {
    const res = await request<ApiResponse<User>>('/api/auth/me');
    return res.data;
  },

  // Dashboard
  async dashboardSummary(): Promise<DashboardSummary> {
    const res = await request<ApiResponse<DashboardSummary>>('/api/dashboard/summary');
    return res.data;
  },

  // Agent
  async chat(message: string, conversationId: number | null): Promise<AgentChatResponse> {
    return request<AgentChatResponse>('/api/agent/chat', {
      method: 'POST',
      body: JSON.stringify({ message, conversationId }),
    });
  },

  // Conversations
  async listConversations(): Promise<PageResponse<ConversationSummary>> {
    const res = await request<ApiResponse<PageResponse<ConversationSummary>>>('/api/conversations?size=50');
    return res.data;
  },
  async getConversation(id: number): Promise<ConversationDetail> {
    const res = await request<ApiResponse<ConversationDetail>>(`/api/conversations/${id}`);
    return res.data;
  },
  async deleteConversation(id: number): Promise<void> {
    await request<ApiResponse<void>>(`/api/conversations/${id}`, { method: 'DELETE' });
  },

  // Tasks
  async listTasks(params: { status?: TaskStatus; priority?: TaskPriority; search?: string }): Promise<PageResponse<Task>> {
    const qs = new URLSearchParams({ size: '50' });
    if (params.status) qs.set('status', params.status);
    if (params.priority) qs.set('priority', params.priority);
    if (params.search?.trim()) qs.set('search', params.search.trim());
    const res = await request<ApiResponse<PageResponse<Task>>>(`/api/tasks?${qs.toString()}`);
    return res.data;
  },
  async createTask(payload: { title: string; description?: string; priority?: TaskPriority; status?: TaskStatus; dueDate?: string | null }): Promise<Task> {
    const res = await request<ApiResponse<Task>>('/api/tasks', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
    return res.data;
  },
  async updateTask(id: number, payload: { title?: string; description?: string; priority?: TaskPriority; status?: TaskStatus; dueDate?: string | null }): Promise<Task> {
    const res = await request<ApiResponse<Task>>(`/api/tasks/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    });
    return res.data;
  },
  async deleteTask(id: number): Promise<void> {
    await request<ApiResponse<void>>(`/api/tasks/${id}`, { method: 'DELETE' });
  },

  // Tools
  async listTools(): Promise<ToolDescriptor[]> {
    const res = await request<ApiResponse<ToolDescriptor[]>>('/api/tools');
    return res.data;
  },

  // Executions
  async listExecutions(): Promise<PageResponse<ToolExecution>> {
    const res = await request<ApiResponse<PageResponse<ToolExecution>>>('/api/executions?size=50');
    return res.data;
  },

  // Approvals
  async listPendingApprovals(): Promise<ApprovalRequest[]> {
    const res = await request<ApiResponse<ApprovalRequest[]>>('/api/approvals/pending');
    return res.data;
  },
  async approve(id: number, note?: string): Promise<ApprovalRequest> {
    const res = await request<ApiResponse<ApprovalRequest>>(`/api/approvals/${id}/approve`, {
      method: 'POST',
      body: JSON.stringify({ note: note || null }),
    });
    return res.data;
  },
  async reject(id: number, note?: string): Promise<ApprovalRequest> {
    const res = await request<ApiResponse<ApprovalRequest>>(`/api/approvals/${id}/reject`, {
      method: 'POST',
      body: JSON.stringify({ note: note || null }),
    });
    return res.data;
  },
};
