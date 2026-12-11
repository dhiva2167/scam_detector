export type MessageStatus =
  | 'PENDING'
  | 'ANALYZING'
  | 'RETRYING'
  | 'COMPLETED'
  | 'FAILED';

export interface AnalyzeRequest {
  content: string;
  sourceType: string;
}

export interface AnalyzeResponse {
  trackingId: string;
  status: MessageStatus;
}

export interface ScamVerdict {
  id: string;
  messageId: string;
  scam: boolean;
  riskScore: number;
  scamType: string;
  threatDbMatch: boolean;
  explanation: string;
  redFlags: string[];
  actionAdvice: string;
  contentHash?: string;
  reportCount: number;
  analyzedAt: string;
}

export interface AnalysisStatusResponse {
  messageId: string;
  status: MessageStatus;
  verdict: ScamVerdict | null;
}

export interface DashboardStats {
  totalScanned: number;
  totalScams: number;
  totalSafe: number;
  avgRiskScore: number;
  topScamTypes: { scamType: string; count: number }[];
}

export interface ThreatDomain {
  id: string;
  domain: string;
  category: string;
  addedAt: string;
}

export interface FeedbackAccuracy {
  totalFeedback: number;
  accurateCount: number;
  falsePositives: number;
  falseNegatives: number;
  accuracyPercent: number;
}

export interface VerdictFeedback {
  id: string;
  messageId: string;
  aiPredictedScam: boolean;
  userConfirmedScam: boolean;
  accurate: boolean;
  comment?: string;
  submittedAt: string;
}

export interface DeadLetterEvent {
  id: string;
  messageId: string;
  originalTopic: string;
  errorMessage: string;
  failedAt: string;
  replayed: boolean;
  replayedAt?: string;
}
