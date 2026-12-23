export interface McpTool {
  id: string;
  serverName: string;
  name: string;
  description: string | null;
  inputSchema: Record<string, unknown>;
  annotations: Record<string, unknown> | null;
  enabled: boolean;
  available: boolean;
  lastSyncedAt: string;
  createdAt: string;
  createdBy: string;
  updatedAt: string | null;
  updatedBy: string | null;
}

export interface UpdateMcpToolStatusRequest {
  enabled: boolean;
}
