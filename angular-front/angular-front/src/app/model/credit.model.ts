export interface CreditResponse {
  reference?: string;
  customerId?: string;
  amount?: number;
  durationMonths?: number;
  status?: string;
  channel?: string;
  decisionReason?: string;
  decidedBy?: string;
  createdAt?: string;
  decidedAt?: string;
}

export interface CreditRequest {
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
}

export interface AppNotification {
  id: string;
  eventId?: string;
  customerId?: string;
  reference?: string;
  status?: string;
  message?: string;
  createdAt?: string;
  seen: boolean;
}

export interface DashboardResponse {
  total: number;
  pending: number;
  accepted: number;
  refused: number;
  averageDecisionDelayMinutes: number | null;
  byChannel: Record<string, number>;
}

export interface LinkCode {
  code: string;
  expiresAt: string;
}

export interface LinkStatus {
  linked: boolean;
  linkedAt?: string;
}
