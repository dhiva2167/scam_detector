import { useState } from 'react';
import { analyzeBatch, getAnalysisStatus } from '../api/client';
import type { AnalysisStatusResponse } from '../types/scam';

interface Props {
  onBatchComplete: () => void;
}

export function BatchTab({ onBatchComplete }: Props) {
  const [rawLines, setRawLines] = useState('');
  const [sourceType, setSourceType] = useState('sms');
  const [items, setItems] = useState<AnalysisStatusResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const lines = rawLines
      .split('\n')
      .map((l) => l.trim())
      .filter(Boolean);

    if (lines.length === 0) return;

    setLoading(true);
    setError(null);
    try {
      const responses = await analyzeBatch(lines.map((content) => ({ content, sourceType })));
      const statuses = await Promise.all(responses.map((r) => getAnalysisStatus(r.trackingId)));
      setItems(statuses);
      onBatchComplete();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Batch request failed');
    } finally {
      setLoading(false);
    }
  }

  async function refreshPending() {
    setLoading(true);
    try {
      const updated = await Promise.all(items.map((item) => getAnalysisStatus(item.messageId)));
      setItems(updated);
      onBatchComplete();
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="bg-white border border-slate-200 rounded-lg p-5 space-y-4">
      <div>
        <h2 className="text-base font-semibold text-slate-900">Bulk Batch Scan</h2>
        <p className="text-xs text-slate-500 mt-0.5">
          Paste up to 20 messages (one per line). Cache hits resolve immediately; new ones queue across Kafka.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="space-y-3">
        <textarea
          rows={6}
          value={rawLines}
          onChange={(e) => setRawLines(e.target.value)}
          placeholder={
            'URGENT: Verify your bank KYC at bit.ly/kyc-now\nHey, are we still on for lunch at 1pm?'
          }
          className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm font-mono focus:outline-none focus:border-slate-500"
        />
        <div className="flex flex-wrap items-center justify-between gap-3">
          <select
            value={sourceType}
            onChange={(e) => setSourceType(e.target.value)}
            className="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm"
          >
            <option value="sms">SMS</option>
            <option value="whatsapp">WhatsApp</option>
            <option value="email">Email</option>
          </select>
          <div className="flex gap-2">
            {items.length > 0 && (
              <button
                type="button"
                onClick={refreshPending}
                disabled={loading}
                className="px-3 py-2 rounded-md border border-slate-300 text-sm text-slate-700 hover:bg-slate-50"
              >
                Refresh Results
              </button>
            )}
            <button
              type="submit"
              disabled={loading}
              className="px-4 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800 disabled:opacity-50"
            >
              {loading ? 'Processing...' : 'Run Batch'}
            </button>
          </div>
        </div>
      </form>

      {error && (
        <div className="text-sm text-red-700 bg-red-50 border border-red-200 rounded px-3 py-2">
          {error}
        </div>
      )}

      {items.length > 0 && (
        <div className="overflow-x-auto border border-slate-200 rounded-md">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-3 py-2 font-medium">Tracking ID</th>
                <th className="px-3 py-2 font-medium">Status</th>
                <th className="px-3 py-2 font-medium">Verdict</th>
                <th className="px-3 py-2 font-medium">Risk</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {items.map((item) => (
                <tr key={item.messageId}>
                  <td className="px-3 py-2 font-mono text-xs text-slate-700">{item.messageId}</td>
                  <td className="px-3 py-2 text-xs font-medium">{item.status}</td>
                  <td className="px-3 py-2 text-xs text-slate-700">
                    {item.verdict ? `${item.verdict.scam ? 'SCAM' : 'SAFE'} — ${item.verdict.scamType}` : '—'}
                  </td>
                  <td className="px-3 py-2 text-xs font-semibold tabular-nums">
                    {item.verdict ? `${item.verdict.riskScore}/100` : '—'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
