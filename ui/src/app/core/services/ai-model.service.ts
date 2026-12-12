import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import { AiModel } from '../models/ai-model';

@Injectable({ providedIn: 'root' })
export class AiModelService {

  private readonly http = inject(HttpClient);
  private readonly url = '/api/admin/ai/models';

  getAll() {
    return this.http.get<ApiResponse<AiModel[]>>(this.url);
  }
}
