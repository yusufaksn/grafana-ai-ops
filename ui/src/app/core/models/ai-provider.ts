export interface AiProvider {
  id: string;
  name: string;
  code: string;
  enabled: boolean;
  apiKeyRef: string | null;
  baseUrlRef: string | null;
}

export interface CreateProviderRequest {
  name: string;
  code: string;
  enabled: boolean;
  apiKeyRef: string | null;
  baseUrlRef: string | null;
}

export type UpdateProviderRequest = CreateProviderRequest;
