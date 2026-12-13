export interface AiSystemPrompt {
  id: string;
  name: string;
  description: string | null;
  content: string;
  enabled: boolean;
  isDefault: boolean;
  createdAt: string;
  createdBy: string | null;
  updatedAt: string | null;
  updatedBy: string | null;
}

export interface CreateAiSystemPromptRequest {
  name: string;
  description?: string | null;
  content: string;
  enabled: boolean;
  isDefault: boolean;
}

export interface UpdateAiSystemPromptRequest {
  name?: string;
  description?: string | null;
  content?: string;
  enabled?: boolean;
  isDefault?: boolean;
}
