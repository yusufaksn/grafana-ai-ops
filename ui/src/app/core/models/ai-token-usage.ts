export interface AiTokenUsageReport {
  usageDate: string;
  userId: string;
  username: string;
  providerName: string;
  modelName: string;
  inputTokens: number;
  outputTokens: number;
  totalTokens: number;
}
