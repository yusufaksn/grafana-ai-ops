import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import {
  AiUsageLimit,
  CreateUsageLimitRequest,
  UpdateUsageLimitRequest
} from '../models/ai-usage-limit';

@Injectable({ providedIn: 'root' })
export class AiUsageLimitService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/admin/ai/usage-limits';

  getAll() {
    return this.http.get<ApiResponse<AiUsageLimit[]>>(this.url);
  }

  create(request: CreateUsageLimitRequest) {
    return this.http.post<ApiResponse<AiUsageLimit>>(
      this.url,
      request
    );
  }

  update(id: string, request: UpdateUsageLimitRequest) {
    return this.http.put<ApiResponse<AiUsageLimit>>(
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
