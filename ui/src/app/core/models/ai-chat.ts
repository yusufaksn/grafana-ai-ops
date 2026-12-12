export interface Conversation {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string | null;
}

export interface ChatRequest {
  modelId: string;
  message: string;
  conversationId: string;
}

export interface ChatResponse {
  conversationId: string;
  response: string;
}

export interface ChatMessage {
  role: 'USER' | 'ASSISTANT';
  content: string;
  html?: string;
}
