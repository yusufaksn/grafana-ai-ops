export interface AiModel {
  id: string;
  providerId: string;
  name: string;
  displayName: string;
  enabled: boolean;
  isDefault: boolean;
}

export interface CreateModelRequest {
  providerId: string;
  name: string;
  displayName: string;
  enabled: boolean;
  isDefault: boolean;
}

export type UpdateModelRequest = CreateModelRequest;
