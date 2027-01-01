# AgentGPT — Autonomous AI Agent Platform

AgentGPT is a full-stack AI agent platform built with **Java 25**, **Spring Boot 3.5.7**, **MySQL 9.x**, **Groq OpenAI-compatible function calling**, and a **React + TypeScript + Vite** frontend.

Users interact in natural language while the agent maintains persistent conversation memory, chooses and executes real tools automatically, logs execution history, and requests explicit human approval before sensitive actions such as sending emails.

## Architecture

```mermaid
flowchart LR
    UI["React + Vite Frontend"] -->|JWT REST API| SEC["Spring Security + JWT"]
    SEC --> AGENT["AgentController / AgentOrchestrator"]
    AGENT --> CONV["ConversationService (MySQL)"]
    AGENT --> LLM["GroqService (openai/gpt-oss-20b)"]
    AGENT --> REG["ToolRegistry (AgentTool beans)"]
    REG --> EXEC["ToolExecutionService"]
    EXEC --> HIST["ToolExecutionHistoryService (MySQL)"]
    AGENT -->|Sensitive Actions| APPR["ApprovalService (MySQL)"]
    EXEC --> TASK["task_management (MySQL)"]
    EXEC --> WX["weather_tool (Open-Meteo)"]
    EXEC --> SEARCH["web_search (Tavily)"]
    EXEC --> CALC["calculator (Safe parser)"]
    EXEC --> TIME["datetime_tool (Java Time)"]
    EXEC --> MAIL["email_tool (SMTP + Approval)"]
```

## Key Features

- **JWT Authentication & Security**: Registration, login, logout (token revocation table), BCrypt password hashing, `USER`/`ADMIN` roles, and strict per-user data isolation.
- **Groq Tool Calling**: Uses `POST /chat/completions` with `tool_choice: auto`, configurable timeouts, temperature, max output tokens, and max tool-execution rounds.
- **Persistent Conversation Memory**: MySQL-backed conversations and chronological chat messages with context-window management.
- **Tool System**: Auto-discovered `AgentTool` Spring beans registered via `ToolRegistry` with JSON Schemas:
  - `task_management` (CRUD + priority, status, due date, filtering)
  - `weather_tool` (Open-Meteo live weather & forecast, no API key required)
  - `web_search` (Tavily; reports unavailable when `TAVILY_API_KEY` is missing)
  - `calculator` (safe recursive-descent parser, no script eval)
  - `datetime_tool` (current time, timezone conversion, date math)
  - `email_tool` (`DRAFT` or `SEND`; `SEND` always requires human approval)
  - `example_tool` (echo test tool)
- **Human Approval Workflow**: Pending approvals are bound to the exact tool + arguments, expire automatically, and can only be approved/rejected by the authenticated owner.
- **Tool Execution History**: Tracks tool name, input, output/error, status, duration (ms), conversation, and user.
- **React + TypeScript Dashboard**: Login, Register, AI Chat, Dashboard stats, Tasks CRUD + filters, Execution History, Pending Approvals, Settings/Profile, and light/dark mode.

## Local Development

### 1. Environment Variables
Copy `.env.example` to `.env` and fill in your values:

```bash
cp .env.example .env
set -a && source .env && set +a
```

### 2. Backend
```bash
mvn clean test
mvn spring-boot:run
```

### 3. Frontend
```bash
cd frontend
npm install
npm run dev
```

## Docker Deployment

```bash
docker compose up --build
```

- Frontend: `http://localhost:3000`
- Backend: `http://localhost:8080`
- Health check: `http://localhost:8080/api/health`

## Testing & Postman

Import [AgentGPT.postman_collection.json](AgentGPT.postman_collection.json) into Postman.

```bash
# Backend unit & slice tests
mvn clean test

# Frontend production build
cd frontend && npm run build
```

## Known Limitations

- Long-conversation summarization currently uses a bounded recent-message window (dropping orphaned leading tool messages to preserve protocol invariants) rather than LLM-generated summaries.
- `web_search` requires `TAVILY_API_KEY` and `email_tool` (`SEND`) requires SMTP configuration (`SMTP_HOST`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM`).
- Google Gemini integration is configured via env vars (`GEMINI_API_KEY`, `GEMINI_MODEL`) as an optional future provider; Groq is the active provider.
