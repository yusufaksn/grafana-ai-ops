import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';

import {
  Conversation,
  ChatMessage,
  ChatMcpServer,
  ChatRequest,
  ChatResponse
} from '../models/ai-chat';

@Injectable({ providedIn: 'root' })
export class AiChatService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/ai';

  getMcpServers() {
    return this.http.get<ApiResponse<ChatMcpServer[]>>(`${this.url}/mcp/servers`);
  }

  getMessages(id: string) {
    return this.http.get<ApiResponse<ChatMessage[]>>(`${this.url}/conversations/${id}/messages`);
  }

  getConversations() {
    return this.http.get<ApiResponse<Conversation[]>>(
      `${this.url}/conversations`
    );
  }

  createConversation(message: string, mcpServerId: string | null) {
    return this.http.post<ApiResponse<Conversation>>(
      `${this.url}/conversations`,
      { message, mcpServerId }
    );
  }

  updateConversation(id: string, title: string) {
    return this.http.put<ApiResponse<Conversation>>(
      `${this.url}/conversations/${id}`,
      { title }
    );
  }

  deleteConversation(id: string) {
    return this.http.delete<ApiResponse<string>>(
      `${this.url}/conversations/${id}`
    );
  }

  chat(request: ChatRequest) {
    return this.http.post<ApiResponse<ChatResponse>>(
      `${this.url}/chat`,
      request
    );
  }
}
