import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import {
  AiSystemPrompt,
  CreateAiSystemPromptRequest,
  UpdateAiSystemPromptRequest
} from '../models/ai-system-prompt';

@Injectable({
  providedIn: 'root'
})
export class AiSystemPromptService {

  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/admin/ai/system-prompts';

  findAll() {
    return this.http.get<ApiResponse<AiSystemPrompt[]>>(
      this.apiUrl
    );
  }

  findById(id: string) {
    return this.http.get<ApiResponse<AiSystemPrompt>>(
      `${this.apiUrl}/${id}`
    );
  }

  findDefault() {
    return this.http.get<ApiResponse<AiSystemPrompt>>(
      `${this.apiUrl}/default`
    );
  }

  create(request: CreateAiSystemPromptRequest) {
    return this.http.post<ApiResponse<AiSystemPrompt>>(
      this.apiUrl, request
    );
  }

  update(id: string, request: UpdateAiSystemPromptRequest) {
    return this.http.put<ApiResponse<AiSystemPrompt>>(
      `${this.apiUrl}/${id}`, request
    );
  }

  delete(id: string) {
    return this.http.delete<ApiResponse<unknown>>(
      `${this.apiUrl}/${id}`
    );
  }

  setDefault(id: string) {
    return this.update(id, {
      isDefault: true
    });
  }
}
