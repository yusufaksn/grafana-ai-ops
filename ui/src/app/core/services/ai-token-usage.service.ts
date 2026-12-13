import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import { AiTokenUsageReport } from '../models/ai-token-usage';

@Injectable({
  providedIn: 'root'
})
export class AiTokenUsageService {

  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/admin/ai/token-usages';

  findUsageReport(startDate: string, endDate: string) {
    return this.http.get<ApiResponse<AiTokenUsageReport[]>>(
      `${this.apiUrl}/report`,
      {
        params: {
          startDate,
          endDate
        }
      }
    );
  }
}
