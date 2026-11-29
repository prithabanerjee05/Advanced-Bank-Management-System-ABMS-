export type UserRole = 'CUSTOMER' | 'ADMIN';
export type UserStatus = 'ACTIVE' | 'SUSPENDED';
export type AccountStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED';
export type TransactionType = 'DEPOSIT' | 'WITHDRAWAL' | 'TRANSFER';
export type TransactionStatus = 'SUCCESS' | 'FAILED' | 'QUARANTINED';
export type AuditSeverity = 'INFO' | 'WARNING' | 'CRITICAL';
export type QuarantineResolution = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface UserProfile {
  userId: number;
  username: string;
  role: UserRole;
  fullName: string;
  email: string;
  phone?: string;
  governmentId?: string;
  address?: string;
  status: UserStatus;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  userId: number;
  username: string;
  role: UserRole;
  fullName: string;
}

export interface AccountSummary {
  accountId: number;
  accountNumber: string;
  balance: number;
  formattedBalance: string;
  currency: string;
  status: AccountStatus;
  ownerName: string;
}

export interface Transaction {
  transactionId: number;
  type: TransactionType;
  amount: number;
  fromAccount?: AccountSummary;
  toAccount?: AccountSummary;
  status: TransactionStatus;
  anomalyScore?: number;
  description?: string;
  createdAt: string;
}

export interface TransactionResponse {
  success: boolean;
  message: string;
  transactionId?: number;
  quarantined: boolean;
  anomalyScore?: number;
  newBalance?: number;
  formattedNewBalance?: string;
  timestamp: string;
}

export interface QuarantineEntry {
  quarantineId: number;
  transaction: Transaction;
  fromAccount: AccountSummary;
  toAccount: AccountSummary;
  amount: number;
  anomalyScore: number;
  featureVector: string; // JSON string
  resolution: QuarantineResolution;
  resolvedBy?: UserProfile;
  resolvedAt?: string;
  notes?: string;
  createdAt: string;
}

export interface AuditLog {
  logId: number;
  user?: UserProfile;
  action: string;
  entityType?: string;
  entityId?: number;
  details?: string; // JSON string
  ipAddress?: string;
  severity: AuditSeverity;
  createdAt: string;
}

export interface AdminDashboardMetrics {
  totalUsers: number;
  activeUsers: number;
  suspendedUsers: number;
  totalAccounts: number;
  totalDepositedFunds: number;
  formattedTotalDepositedFunds: string;
  totalTransactions: number;
  pendingQuarantineCount: number;
  criticalAuditCount: number;
  transactionsByType: Record<TransactionType, number>;
}

export interface HealthResponse {
  status: string;
  service: string;
  version: string;
  timestamp: string;
  components?: {
    database?: {
      status: string;
      details: string;
    };
    mlService?: {
      status: string;
      details: string;
    };
  };
}

export interface MarketIndex {
  indexName: string;
  ticker: string;
  currentValue: number;
  change: number;
  changePercent: number;
  status: string;
  currency: string;
  lastUpdated: string;
  dataSource: string;
  isLive: boolean;
  intradayPoints: number[];
}

export interface StockQuote {
  symbol: string;
  companyName: string;
  exchange: string;
  currentPrice: number;
  change: number;
  changePercent: number;
  openPrice: number;
  highPrice: number;
  lowPrice: number;
  previousClose: number;
  volume: number;
  currency: string;
  lastUpdated: string;
  dataSource: string;
  isLive: boolean;
  historicalPoints: number[];
}

export interface MarketNews {
  id: string;
  title: string;
  summary: string;
  publisher: string;
  publishedAt: string;
  url: string;
  category: string;
  attributionNotice: string;
}

export interface MarketProviderStatus {
  providerName: string;
  isApiKeyConfigured: boolean;
  feedStatus: string;
  exchangeConnection: string;
  refreshInterval: string;
}
