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
