import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import {
  AiProvider,
  CreateProviderRequest,
  UpdateProviderRequest
} from '../models/ai-provider';

@Injectable({ providedIn: 'root' })
export class AiProviderService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/admin/ai/providers';

  getAll() {
    return this.http.get<ApiResponse<AiProvider[]>>(this.url);
  }

  create(request: CreateProviderRequest) {
    return this.http.post<ApiResponse<AiProvider>>(
      this.url,
      request
    );
  }

  update(id: string, request: UpdateProviderRequest) {
    return this.http.put<ApiResponse<AiProvider>>(
      `${this.url}/${id}`,
      request
    );
  }

  delete(id: string) {
    return this.http.delete<Omit<ApiResponse<void>, 'data'>>(
      `${this.url}/${id}`
    );
  }
}
