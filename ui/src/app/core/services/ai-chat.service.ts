import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';

import {
  Conversation,
  ChatRequest,
  ChatResponse
} from '../models/ai-chat';

@Injectable({ providedIn: 'root' })
export class AiChatService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/ai';

  getConversations() {
    return this.http.get<ApiResponse<Conversation[]>>(
      `${this.url}/conversations`
    );
  }

  createConversation(message: string) {
    return this.http.post<ApiResponse<Conversation>>(
      `${this.url}/conversations`,
      { message }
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
