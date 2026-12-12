export type PeriodType = 'DAILY' | 'MONTHLY';

export interface AiUsageLimit {
  id: string;
  userId: string;
  modelId: string;
  periodType: PeriodType;
  tokenLimit: number;
}

export interface CreateUsageLimitRequest {
  userId: string;
  modelId: string;
  periodType: PeriodType;
  tokenLimit: number;
}

export interface UpdateUsageLimitRequest {
  tokenLimit: number;
}
