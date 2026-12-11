import { useCallback, useEffect, useState } from 'react';
import { Shield } from 'lucide-react';
import { getFeedbackAccuracy, getStats } from './api/client';
import { BatchTab } from './components/BatchTab';
import { OpsTab } from './components/OpsTab';
import { ScannerTab } from './components/ScannerTab';
import { ThreatIntelTab } from './components/ThreatIntelTab';
import type { DashboardStats, FeedbackAccuracy } from './types/scam';

type Tab = 'scanner' | 'batch' | 'intel' | 'ops';

export default function App() {
  const [tab, setTab] = useState<Tab>('scanner');
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [accuracy, setAccuracy] = useState<FeedbackAccuracy | null>(null);

  const loadHeaderMetrics = useCallback(async () => {
    try {
      const [s, a] = await Promise.all([getStats(), getFeedbackAccuracy()]);
      setStats(s);
      setAccuracy(a);
    } catch {
      // backend might be starting up
    }
  }, []);

  useEffect(() => {
    let active = true;
    Promise.all([getStats(), getFeedbackAccuracy()])
      .then(([s, a]) => {
        if (!active) return;
        setStats(s);
        setAccuracy(a);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  const tabs: { id: Tab; label: string }[] = [
    { id: 'scanner', label: 'Scanner' },
    { id: 'batch', label: 'Batch Scan' },
    { id: 'intel', label: 'Threat Intel & History' },
    { id: 'ops', label: 'Kafka DLQ Ops' },
  ];

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="bg-white border-b border-slate-200">
        <div className="max-w-5xl mx-auto px-4 py-4 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-2.5">
            <Shield className="w-6 h-6 text-slate-900" />
            <div>
              <h1 className="text-lg font-semibold leading-tight">Scam Detector</h1>
              <p className="text-xs text-slate-500">Kafka + Threat DB + Gemini Analysis</p>
            </div>
          </div>

          <div className="flex flex-wrap gap-6 text-sm">
            <div>
              <div className="text-xs text-slate-500">Scanned</div>
              <div className="font-semibold tabular-nums">{stats ? stats.totalScanned : '—'}</div>
            </div>
            <div>
              <div className="text-xs text-slate-500">Scams Caught</div>
              <div className="font-semibold text-red-600 tabular-nums">
                {stats ? stats.totalScams : '—'}
              </div>
            </div>
            <div>
              <div className="text-xs text-slate-500">Avg Risk</div>
              <div className="font-semibold tabular-nums">{stats ? stats.avgRiskScore : '—'}</div>
            </div>
            <div>
              <div className="text-xs text-slate-500">Feedback Accuracy</div>
              <div className="font-semibold text-emerald-700 tabular-nums">
                {accuracy ? `${accuracy.accuracyPercent}%` : '—'}
              </div>
            </div>
          </div>
        </div>

        <div className="max-w-5xl mx-auto px-4 flex gap-6 border-t border-slate-100">
          {tabs.map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id)}
              className={`py-2.5 text-sm font-medium border-b-2 transition-colors ${
                tab === t.id
                  ? 'border-slate-900 text-slate-900'
                  : 'border-transparent text-slate-500 hover:text-slate-800'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>
      </header>

      <main className="max-w-5xl mx-auto px-4 py-6">
        {tab === 'scanner' && <ScannerTab onVerdictComplete={loadHeaderMetrics} />}
        {tab === 'batch' && <BatchTab onBatchComplete={loadHeaderMetrics} />}
        {tab === 'intel' && <ThreatIntelTab />}
        {tab === 'ops' && <OpsTab />}
      </main>
    </div>
  );
}
