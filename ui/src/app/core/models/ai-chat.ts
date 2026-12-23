export interface ChatMcpServer {
  id: string;
  name: string;
  available: boolean;
}

export interface Conversation {
  mcpServerId?: string | null;
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string | null;
}

export interface ChatRequest {
  mcpServerId: string | null;
  modelId: string;
  message: string;
  conversationId: string;
}

export interface ChatResponse {
  conversationId: string;
  response: string;
}

export interface ChatMessage {
  mcpServerId?: string | null;
  role: 'USER' | 'ASSISTANT';
  content: string;
  html?: string;
}
