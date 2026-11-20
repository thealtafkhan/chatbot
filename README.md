# AI Chat Assistant

A production-quality, modern, full-stack AI conversational assistant built for the **Quantiphi Vibe Coding Assessment – AMU**.

Features real-time Server-Sent Events (SSE) streaming from OpenAI, multi-tone conversational personality adaptation, PostgreSQL persistence with Spring Data JPA, comprehensive conversation history management, markdown rendering with code snippet copying, and response regeneration.

---

## 🌟 Key Features

### 1. Modern Conversational UI / UX
- **Distinct Chat Bubbles**: Elegant layout differentiating User prompts (purple/indigo) and AI responses (gradient badge & slate container).
- **Markdown & Code Formatting**: High-fidelity markdown rendering with GitHub Flavored Markdown (tables, blockquotes, lists).
- **Code Block Utility**: Dedicated code blocks with syntax styling, language badge, and a one-click **Copy Code** button.
- **Auto-Scrolling**: Automatically scrolls smoothly to the latest response chunk as the AI generates it.
- **Empty State & Suggestion Cards**: Clean SaaS welcome screen featuring interactive prompt suggestions when starting a fresh chat.
- **Responsive Layout**: Collapsible sidebar with support for desktop and mobile viewports.

### 2. Mandatory Real-Time Streaming (SSE)
- **Token-by-Token Streaming**: Responses appear progressively in real time instead of waiting for full generation.
- **Spring MVC SseEmitter**: Browser-facing HTTP Server-Sent Events connection with dedicated `chunk`, `complete`, and `error` events.
- **Database Persistence on Stream Finish**: Once streaming completes, the entire response is validated and committed into the PostgreSQL database.
- **Concurrency Locking**: Backend safeguards against duplicate simultaneous requests while a response is actively generating.

### 3. Tone Selector Toggle
Three distinct tone personalities selectable directly from the chat input:
- **PROFESSIONAL**: Formal language, well-structured, clear, and articulate communication.
- **CASUAL**: Friendly, conversational, approachable explanations with natural language.
- **CONCISE**: Direct, short answers focusing purely on essential information without fluff.
*Implementation Note*: Tone selection is strictly enforced on the server side via system instruction modification before dispatching to the OpenAI API.

### 4. Conversation History Sidebar
- **Persistent Storage**: All conversations and messages are persisted in PostgreSQL.
- **Automatic Title Generation**: Automatically generates a concise title from the user's first prompt.
- **Timestamp Tracking**: Tracks and formats creation and last-updated relative timestamps (e.g., "Just now", "5m ago").
- **Seamless Switching**: Switch between conversations without losing context or active state.
- **New Chat & Delete Chat**: One-click new conversation creation and instant deletion.

### 5. Additional Mandatory Features
- **Feature 1: Regenerate Response**: Regenerates the latest AI response using the prior user prompt and tone, replacing the previous answer and updating PostgreSQL.
- **Feature 2: Copy Response**: One-click copy for the entire AI response with an animated "Copied successfully" confirmation toast.

---

## 🛠️ Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Frontend** | React 19, Vite, Tailwind CSS 4, Lucide React, React Markdown, Remark GFM |
| **Backend** | Java 17, Spring Boot 3.3.5, Spring MVC (SseEmitter), Spring Data JPA, Hibernate, Bean Validation |
| **Database** | PostgreSQL |
| **AI Providers** | **Google Gemini API** (`gemini-3.5-flash-lite`, `gemini-3.8-flash`) & **OpenAI API** (`gpt-4o-mini`, `gpt-4o`) with real-time SSE streaming |
| **Communication** | REST APIs + Server-Sent Events (SSE) streaming |

---

## 📁 Project Architecture & Directory Structure

```text
vibe_Coding_Project/
├── .env.example                     # Example environment variables template
├── .gitignore                       # Git ignore rules for build artifacts & credentials
├── README.md                        # Documentation and setup instructions
│
├── backend/                         # Spring Boot Application
│   ├── pom.xml                      # Maven dependencies (Spring Boot, JPA, PostgreSQL, Validation)
│   └── src/
│       └── main/
│           ├── java/com/amu/aichat/
│           │   ├── AiChatAssistantApplication.java # Spring Boot main class
│           │   ├── config/
│           │   │   ├── CorsConfig.java             # CORS filter configuration
│           │   │   └── OpenAIProperties.java       # OpenAI configuration properties
│           │   ├── controller/
│           │   │   ├── ChatController.java         # SSE streaming & regenerate endpoints
│           │   │   └── ConversationController.java # CRUD conversation endpoints
│           │   ├── dto/
│           │   │   ├── ChatMessageResponse.java    # Message response payload
│           │   │   ├── ChatRequest.java            # Prompt & tone request payload
│           │   │   └── ConversationResponse.java   # Conversation response payload
│           │   ├── exception/
│           │   │   ├── GlobalExceptionHandler.java # Centralized REST exception handler
│           │   │   ├── OpenAIConfigurationException.java # Explicit API key config exception
│           │   │   └── ResourceNotFoundException.java   # 404 handler
│           │   ├── model/
│           │   │   ├── ChatMessage.java            # JPA Message entity
│           │   │   ├── Conversation.java           # JPA Conversation entity
│           │   │   └── Tone.java                   # Enum with system prompt modifiers
│           │   ├── repository/
│           │   │   ├── ChatMessageRepository.java  # Spring Data JPA Repository
│           │   │   └── ConversationRepository.java # Spring Data JPA Repository
│           │   └── service/
│           │       ├── ChatService.java            # Stream orchestrator & concurrency lock
│           │       ├── ConversationService.java    # Conversation history & title generator
│           │       └── OpenAIService.java          # OpenAI HTTP SSE client
│           └── resources/
│               └── application.properties          # Server port, PostgreSQL & OpenAI configs
│
└── frontend/                        # React + Vite Application
    ├── package.json
    ├── vite.config.js               # Vite config with Tailwind CSS & API proxy (/api -> :8080)
    └── src/
        ├── App.jsx                  # Main application state & layout coordinator
        ├── index.css                # Tailwind CSS imports & animations
        ├── main.jsx                 # React root renderer
        ├── components/
        │   ├── CodeBlock.jsx        # Syntax highlighted code box with copy button
        │   ├── EmptyState.jsx       # Welcome screen with interactive prompt cards
        │   ├── InputArea.jsx        # Multi-line message input, Shift+Enter, tone toggle
        │   ├── MessageItem.jsx      # Message bubble, markdown parser, copy/regenerate
        │   ├── Sidebar.jsx          # Conversation history drawer & new chat button
        │   └── ToneSelector.jsx     # Professional, Casual, Concise selector
        └── services/
            └── api.js               # REST & SSE stream consumer (ReadableStream fetch)
```

---

## 🗄️ Database Design (PostgreSQL)

The database schema utilizes two relational tables connected via a foreign key relationship with cascading operations:

### 1. `conversations` Table
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `VARCHAR(36)` | PRIMARY KEY | Unique conversation UUID |
| `title` | `VARCHAR(255)` | NOT NULL | Derived from first user prompt |
| `created_at` | `TIMESTAMP` | NOT NULL | Creation timestamp |
| `updated_at` | `TIMESTAMP` | NOT NULL | Last message timestamp |

### 2. `chat_messages` Table
| Column | Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `VARCHAR(36)` | PRIMARY KEY | Unique message UUID |
| `conversation_id` | `VARCHAR(36)` | FOREIGN KEY, NOT NULL | References `conversations(id)` |
| `role` | `VARCHAR(20)` | NOT NULL | `user` or `assistant` |
| `content` | `TEXT` | NOT NULL | Message text / Markdown content |
| `timestamp` | `TIMESTAMP` | NOT NULL | Message creation timestamp |
| `tone` | `VARCHAR(20)` | NULLABLE | Response tone (`PROFESSIONAL`, `CASUAL`, `CONCISE`) |

---

## 🚀 Setup and Execution Instructions

### Prerequisites
- **Java 17** or higher
- **Node.js 18+** and **npm**
- **Maven 3.8+**
- **PostgreSQL Database** (A pre-configured live PostgreSQL connection is provided by default; you can also point to any local or cloud PostgreSQL instance)

---

### Step 1: Configure Environment Variables

Set your OpenAI API key as an environment variable before launching the backend:

#### On Windows (PowerShell):
```powershell
$env:OPENAI_API_KEY="sk-your-actual-openai-api-key"
```

#### On Linux / macOS (Bash / Zsh):
```bash
export OPENAI_API_KEY="sk-your-actual-openai-api-key"
```

> **Note**: If `OPENAI_API_KEY` is not provided, the backend will return a clear HTTP 503 / SSE error explaining that the OpenAI API key needs to be configured, without silently replacing it with mock data.

---

### Step 2: Build and Run Backend (Spring Boot)

Navigate to the `backend` folder:
```bash
cd backend
mvn clean package -DskipTests
java -jar target/ai-chat-assistant-1.0.0.jar
```
*(Or use `mvn spring-boot:run`)*

The Spring Boot backend will start on **http://localhost:8080**.

---

### Step 3: Run Frontend (React + Vite)

In a separate terminal, navigate to the `frontend` folder:
```bash
cd frontend
npm install
npm run dev
```

The frontend will run on **http://localhost:3000** with an automated proxy forwarding all `/api` requests to **http://localhost:8080**.

Open your browser and navigate to:
```text
http://localhost:3000
```

---

## 🔌 API Endpoints Documentation

### 1. Conversation Management
- **`POST /api/conversations`**
  - Description: Create a new conversation.
  - Response: `201 Created` with `ConversationResponse` JSON.
  
- **`GET /api/conversations`**
  - Description: Retrieve all conversations ordered by `updatedAt` descending.
  - Response: `200 OK` with JSON array of conversations.

- **`GET /api/conversations/{id}`**
  - Description: Retrieve a single conversation with all its associated ordered messages.
  - Response: `200 OK` with complete conversation history.

- **`DELETE /api/conversations/{id}`**
  - Description: Delete a conversation and all its messages.
  - Response: `204 No Content`.

### 2. Real-Time Streaming & AI
- **`POST /api/conversations/{id}/messages/stream`**
  - Description: Send user prompt and stream back AI response chunks via Server-Sent Events (SSE).
  - Headers: `Accept: text/event-stream`, `Content-Type: application/json`
  - Body:
    ```json
    {
      "prompt": "Explain database indexing in simple terms",
      "tone": "PROFESSIONAL"
    }
    ```
  - Events returned:
    - `event: chunk` -> `data: <text_chunk>`
    - `event: complete` -> `data: <persisted_message_json>`
    - `event: error` -> `data: {"error": "<message>"}`

- **`POST /api/conversations/{id}/messages/regenerate`**
  - Description: Regenerate the latest assistant response using previous prompt and tone.
  - Headers: `Accept: text/event-stream`
  - Events returned: identical SSE chunk and complete sequence, replacing prior response in database.

---

## 🔒 Security & Best Practices

1. **Zero Hardcoded Secrets**: Secrets and API keys are read strictly from runtime environment variables.
2. **Input Validation**: Backend validates incoming prompts for null/empty states and enforces length constraints (`@NotBlank`, `@Size`).
3. **Graceful Error Handling**: Global exception handler (`@RestControllerAdvice`) returns standard JSON error responses with exact HTTP status codes.
4. **CORS Security**: Cross-Origin Resource Sharing is controlled and restricted to authorized origin ports.
