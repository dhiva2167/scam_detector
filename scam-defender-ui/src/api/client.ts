import type {
  AnalysisStatusResponse,
  AnalyzeRequest,
  AnalyzeResponse,
  DashboardStats,
  DeadLetterEvent,
  FeedbackAccuracy,
  ScamVerdict,
  ThreatDomain,
  VerdictFeedback,
} from '../types/scam';

const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { 'Content-Type': 'application/json', ...options?.headers },
    ...options,
  });

  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const errBody = await res.json();
      if (errBody.fields) {
        message = Object.values(errBody.fields).join(', ');
      } else if (errBody.message) {
        message = errBody.message;
      }
    } catch {
      // keep fallback status message if response is not JSON
    }
    throw new Error(message);
  }

  if (res.status === 204) {
    return undefined as T;
  }
  return res.json() as Promise<T>;
}

export async function analyzeMessage(
  body: AnalyzeRequest
): Promise<{ data: AnalyzeResponse; cacheHit: boolean }> {
  const res = await fetch(`${API_BASE}/analyze`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });

  if (!res.ok) {
    let msg = `Request failed (${res.status})`;
    try {
      const err = await res.json();
      msg = err.fields ? Object.values(err.fields).join(', ') : err.message || msg;
    } catch {
      // ignore non-json
    }
    throw new Error(msg);
  }

  const data = (await res.json()) as AnalyzeResponse;
  return { data, cacheHit: res.status === 200 };
}

export function analyzeBatch(messages: AnalyzeRequest[]): Promise<AnalyzeResponse[]> {
  return request<AnalyzeResponse[]>('/analyze/batch', {
    method: 'POST',
    body: JSON.stringify({ messages }),
  });
}

export function getAnalysisStatus(messageId: string): Promise<AnalysisStatusResponse> {
  return request<AnalysisStatusResponse>(`/dashboard/status/${messageId}`);
}

export function subscribeToAnalysis(
  messageId: string,
  onUpdate: (data: AnalysisStatusResponse) => void,
  onError: () => void
): () => void {
  const source = new EventSource(`${API_BASE}/dashboard/stream/${messageId}`);

  source.addEventListener('status', (event) => {
    const parsed = JSON.parse((event as MessageEvent).data) as AnalysisStatusResponse;
    onUpdate(parsed);
    if (parsed.status === 'COMPLETED' || parsed.status === 'FAILED') {
      source.close();
    }
  });

  source.onerror = () => {
    source.close();
    onError();
  };

  return () => source.close();
}

export function getStats(): Promise<DashboardStats> {
  return request<DashboardStats>('/dashboard/stats');
}

export function getRecentVerdicts(): Promise<ScamVerdict[]> {
  return request<ScamVerdict[]>('/dashboard/recent');
}

export function getViralScams(): Promise<ScamVerdict[]> {
  return request<ScamVerdict[]>('/dashboard/viral');
}

export function searchVerdicts(params: {
  scam?: string;
  minRisk?: string;
  q?: string;
}): Promise<ScamVerdict[]> {
  const query = new URLSearchParams();
  if (params.scam) query.set('scam', params.scam);
  if (params.minRisk) query.set('minRisk', params.minRisk);
  if (params.q?.trim()) query.set('q', params.q.trim());
  const qs = query.toString();
  return request<ScamVerdict[]>(`/dashboard/search${qs ? `?${qs}` : ''}`);
}

export function getThreatDomains(): Promise<ThreatDomain[]> {
  return request<ThreatDomain[]>('/threats/domains');
}

export function addThreatDomain(domain: string, category: string): Promise<ThreatDomain> {
  return request<ThreatDomain>('/threats/domains', {
    method: 'POST',
    body: JSON.stringify({ domain, category }),
  });
}

export function deleteThreatDomain(id: string): Promise<void> {
  return request<void>(`/threats/domains/${id}`, { method: 'DELETE' });
}

export function submitFeedback(
  messageId: string,
  actualScam: boolean,
  comment?: string
): Promise<VerdictFeedback> {
  return request<VerdictFeedback>(`/feedback/${messageId}`, {
    method: 'POST',
    body: JSON.stringify({ actualScam, comment }),
  });
}

export function getFeedbackAccuracy(): Promise<FeedbackAccuracy> {
  return request<FeedbackAccuracy>('/feedback/accuracy');
}

export function getDeadLetters(): Promise<DeadLetterEvent[]> {
  return request<DeadLetterEvent[]>('/ops/dlq');
}

export function replayDeadLetter(messageId: string): Promise<AnalyzeResponse> {
  return request<AnalyzeResponse>(`/ops/dlq/${messageId}/replay`, {
    method: 'POST',
  });
}
