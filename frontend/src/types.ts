export type Role = 'USER' | 'ADMIN';
export type TaskStatus = 'PENDING' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH';
export type ExecutionStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'REQUIRES_APPROVAL' | 'REJECTED';
export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'EXPIRED' | 'FAILED';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface User {
  id: number;
  name: string;
  email: string;
  role: Role;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  user: User;
}

export interface ToolDescriptor {
  name: string;
  description: string;
}

export interface ToolCallSummary {
  toolName: string;
  status: string;
}

export interface PendingApprovalSummary {
  id: number;
  toolName: string;
  reason: string;
}

export interface AgentChatResponse {
  success: boolean;
  conversationId: number;
  message: string;
  toolCalls: ToolCallSummary[];
  pendingApprovals: PendingApprovalSummary[];
}

export interface ConversationSummary {
  id: number;
  title: string;
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessage {
  id: number;
  role: 'SYSTEM' | 'USER' | 'ASSISTANT' | 'TOOL';
  content: string | null;
  toolCallId: string | null;
  toolName: string | null;
  createdAt: string;
}

export interface ConversationDetail {
  id: number;
  title: string;
  createdAt: string;
  updatedAt: string;
  messages: ChatMessage[];
}

export interface Task {
  id: number;
  title: string;
  description: string | null;
  status: TaskStatus;
  priority: TaskPriority;
  dueDate: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ToolExecution {
  id: number;
  conversationId: number | null;
  toolName: string;
  inputParameters: string | null;
  outputResult: string | null;
  status: ExecutionStatus;
  errorMessage: string | null;
  durationMs: number | null;
  startedAt: string;
  completedAt: string | null;
}

export interface ApprovalRequest {
  id: number;
  conversationId: number | null;
  toolName: string;
  inputArgumentsJson: string;
  reason: string | null;
  status: ApprovalStatus;
  executionResultJson: string | null;
  decisionNote: string | null;
  createdAt: string;
  expiresAt: string;
  decidedAt: string | null;
}

export interface DashboardSummary {
  totalConversations: number;
  totalTasks: number;
  completedTasks: number;
  pendingTasks: number;
  pendingApprovals: number;
  totalExecutions: number;
  recentExecutions: ToolExecution[];
}
