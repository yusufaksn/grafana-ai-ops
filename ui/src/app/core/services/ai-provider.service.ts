import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import { AiProvider } from '../models/ai-provider';

@Injectable({ providedIn: 'root' })
export class AiProviderService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/admin/ai/providers';

  getAll() {
    return this.http.get<ApiResponse<AiProvider[]>>(this.url);
  }
}
