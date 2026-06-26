export interface ContractHistory {
  contractNumber: string;
  meterType: string | null;
  consumedVolume: number | null;
  consumptionIndex: number | null;
  readingDate: string | null;
  region: number | null;
}

export interface ContractData {
  consumptionId: number;
  contractNumber: string;
  subscriptionCategory: string | null;
  billingCategory: string | null;
  urbanType: string | null;
  creationDate: string | null;
  meterState: string | null;
  meterType: string | null;
  readingYear: number | null;
  readingMonth: number | null;
  readingDate: string | null;
  consumptionIndex: number | null;
  consumedVolume: number | null;
  region: number | null;
}

export type ContractPayload = Omit<ContractData, 'consumptionId'>;

export interface ContractFilters {
  contractPrefix?: string;
  meterType?: string;
  region?: number | null;
  fromDate?: string;
  toDate?: string;
}

export interface PredictionResponse {
  contractNumber: string;
  probability: number;
  risky: boolean;
  threshold: number | null;
}

export interface MLModelOption {
  id: number | null;
  modelName: string;
  active: boolean;
  modelWeight: number | null;
  description: string | null;
}

export interface FraudPrediction {
  id: number;
  contractNumber: string;
  fraudProbability: number;
  risky: boolean;
  threshold: number | null;
  modelUsed: string | null;
  predictedAt: string | null;
}

export interface PredictionHistoryFilters {
  contractPrefix?: string;
  risky?: boolean | null;
  fromDate?: string;
  toDate?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface BatchPredictionResponse {
  totalContracts: number;
  riskyContracts: number;
  predictions: PredictionResponse[];
}

export interface FlaskHealth {
  status?: string;
  models_loaded?: number;
  threshold?: number;
  available_models?: string[];
  model_weights?: Record<string, number>;
  [key: string]: unknown;
}

export interface ThresholdResponse {
  status?: string;
  threshold: number;
  [key: string]: unknown;
}

export interface LoginResponse {
  token: string;
  username: string;
  role: string;
}

export interface AppUser {
  id: number;
  username: string;
  email: string;
  role: 'ADMIN' | 'USER';
  createdAt: string | null;
}

export interface UserPayload {
  username: string;
  email: string;
  role: 'ADMIN' | 'USER';
  password?: string | null;
}

export interface ActionLog {
  id: number;
  userId: number;
  userEmail: string | null;
  action: string;
  targetTable: string;
  targetId: number | null;
  details: string | null;
  createdAt: string;
}

export interface ActionLogFilters {
  userEmail?: string;
  action?: string;
}
