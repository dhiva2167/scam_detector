import { useEffect, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { getDeadLetters, replayDeadLetter } from '../api/client';
import type { DeadLetterEvent } from '../types/scam';

export function OpsTab() {
  const [events, setEvents] = useState<DeadLetterEvent[]>([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

  async function loadDlq() {
    setLoading(true);
    try {
      setEvents(await getDeadLetters());
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    let active = true;
    getDeadLetters()
      .then((data) => {
        if (active) setEvents(data);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  async function handleReplay(messageId: string) {
    setNotice(null);
    try {
      await replayDeadLetter(messageId);
      setNotice(`Replayed ${messageId} back into Kafka.`);
      await loadDlq();
    } catch (err) {
      setNotice(err instanceof Error ? err.message : 'Replay failed');
    }
  }

  return (
    <div className="bg-white border border-slate-200 rounded-lg p-5 space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-base font-semibold text-slate-900">Dead Letter Queue (DLT)</h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Messages that exhausted 3 Kafka retry attempts land here for inspection and manual replay.
          </p>
        </div>
        <button
          type="button"
          onClick={loadDlq}
          disabled={loading}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md border border-slate-300 text-xs font-medium text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          Refresh
        </button>
      </div>

      {notice && (
        <div className="text-xs bg-slate-100 border border-slate-200 rounded px-3 py-2 text-slate-800">
          {notice}
        </div>
      )}

      {events.length === 0 ? (
        <p className="text-sm text-slate-500 py-4">No failed messages in the Dead Letter Queue.</p>
      ) : (
        <div className="overflow-x-auto border border-slate-200 rounded-md">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-3 py-2 font-medium">Message ID</th>
                <th className="px-3 py-2 font-medium">Error</th>
                <th className="px-3 py-2 font-medium">Status</th>
                <th className="px-3 py-2 font-medium text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {events.map((ev) => (
                <tr key={ev.id}>
                  <td className="px-3 py-2 font-mono text-xs text-slate-800">{ev.messageId}</td>
                  <td className="px-3 py-2 text-xs text-red-700 max-w-md truncate">{ev.errorMessage}</td>
                  <td className="px-3 py-2 text-xs">
                    {ev.replayed ? (
                      <span className="text-emerald-700 font-medium">Replayed</span>
                    ) : (
                      <span className="text-amber-700 font-medium">Needs Replay</span>
                    )}
                  </td>
                  <td className="px-3 py-2 text-right">
                    <button
                      type="button"
                      onClick={() => handleReplay(ev.messageId)}
                      className="px-2.5 py-1 rounded border border-slate-300 text-xs font-medium hover:bg-slate-100"
                    >
                      Replay
                    </button>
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
