import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import {
  AiModel,
  CreateModelRequest,
  UpdateModelRequest
} from '../models/ai-model';

@Injectable({ providedIn: 'root' })
export class AiModelService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/admin/ai/models';

  getAll() {
    return this.http.get<ApiResponse<AiModel[]>>(this.url);
  }

  create(request: CreateModelRequest) {
    return this.http.post<ApiResponse<AiModel>>(
      this.url,
      request
    );
  }

  update(id: string, request: UpdateModelRequest) {
    return this.http.put<ApiResponse<AiModel>>(
      `${this.url}/${id}`,
      request
    );
  }

  delete(id: string) {
    return this.http.delete<ApiResponse<string>>(
      `${this.url}/${id}`
    );
  }
}
