import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from '../models/api-response';
import {
  McpTool,
  UpdateMcpToolStatusRequest
} from '../models/mcp-tool';

@Injectable({
  providedIn: 'root'
})
export class McpToolService {

  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/admin/mcp/tools';

  findAll() {
    return this.http.get<ApiResponse<McpTool[]>>(
      this.apiUrl
    );
  }

  findById(id: string) {
    return this.http.get<ApiResponse<McpTool>>(
      `${this.apiUrl}/${id}`
    );
  }

  updateStatus(id: string, request: UpdateMcpToolStatusRequest) {
    return this.http.patch<ApiResponse<McpTool>>(
      `${this.apiUrl}/${id}/status`,
      request
    );
  }

  sync() {
    return this.http.post<ApiResponse<string[]>>(
      `${this.apiUrl}/sync`,
      {}
    );
  }
}
