import { useEffect, useState } from 'react';
import { Trash2 } from 'lucide-react';
import {
  addThreatDomain,
  deleteThreatDomain,
  getThreatDomains,
  getViralScams,
  searchVerdicts,
} from '../api/client';
import type { ScamVerdict, ThreatDomain } from '../types/scam';

export function ThreatIntelTab() {
  const [domains, setDomains] = useState<ThreatDomain[]>([]);
  const [viral, setViral] = useState<ScamVerdict[]>([]);
  const [verdicts, setVerdicts] = useState<ScamVerdict[]>([]);

  const [newDomain, setNewDomain] = useState('');
  const [newCategory, setNewCategory] = useState('phishing');
  const [domainError, setDomainError] = useState<string | null>(null);

  const [q, setQ] = useState('');
  const [scamFilter, setScamFilter] = useState('');
  const [minRisk, setMinRisk] = useState('');

  useEffect(() => {
    let active = true;
    Promise.all([getThreatDomains(), getViralScams(), searchVerdicts({})])
      .then(([d, v, s]) => {
        if (!active) return;
        setDomains(d);
        setViral(v);
        setVerdicts(s);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  async function handleAddDomain(e: React.FormEvent) {
    e.preventDefault();
    if (!newDomain.trim()) return;
    setDomainError(null);
    try {
      await addThreatDomain(newDomain, newCategory);
      setNewDomain('');
      setDomains(await getThreatDomains());
    } catch (err) {
      setDomainError(err instanceof Error ? err.message : 'Could not add domain');
    }
  }

  async function handleDeleteDomain(id: string) {
    await deleteThreatDomain(id);
    setDomains((prev) => prev.filter((d) => d.id !== id));
  }

  async function handleSearch(e: React.FormEvent) {
    e.preventDefault();
    setVerdicts(await searchVerdicts({ q, scam: scamFilter, minRisk }));
  }

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <div className="bg-white border border-slate-200 rounded-lg p-5 space-y-3">
          <h2 className="text-base font-semibold text-slate-900">Malicious Domain Blocklist</h2>
          <form onSubmit={handleAddDomain} className="flex flex-wrap gap-2">
            <input
              type="text"
              value={newDomain}
              onChange={(e) => setNewDomain(e.target.value)}
              placeholder="e.g. fake-sbi-kyc.xyz"
              className="flex-1 min-w-40 rounded-md border border-slate-300 px-2.5 py-1.5 text-sm"
              required
            />
            <input
              type="text"
              value={newCategory}
              onChange={(e) => setNewCategory(e.target.value)}
              placeholder="category"
              className="w-28 rounded-md border border-slate-300 px-2.5 py-1.5 text-sm"
            />
            <button
              type="submit"
              className="px-3 py-1.5 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
            >
              Add
            </button>
          </form>
          {domainError && <p className="text-xs text-red-600">{domainError}</p>}

          <div className="divide-y divide-slate-100 border border-slate-200 rounded-md max-h-64 overflow-y-auto">
            {domains.length === 0 ? (
              <p className="text-xs text-slate-500 p-3">No blocklisted domains yet.</p>
            ) : (
              domains.map((d) => (
                <div key={d.id} className="flex items-center justify-between px-3 py-2 text-sm">
                  <div>
                    <span className="font-mono text-slate-800">{d.domain}</span>
                    <span className="ml-2 text-xs text-slate-500">({d.category})</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleDeleteDomain(d.id)}
                    className="text-slate-400 hover:text-red-600 p-1"
                    title="Remove domain"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-lg p-5 space-y-3">
          <h2 className="text-base font-semibold text-slate-900">Top Repeated Scams</h2>
          <div className="divide-y divide-slate-100 border border-slate-200 rounded-md max-h-72 overflow-y-auto">
            {viral.length === 0 ? (
              <p className="text-xs text-slate-500 p-3">No scams recorded yet.</p>
            ) : (
              viral.map((v) => (
                <div key={v.id} className="p-3 space-y-1">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold text-red-700">{v.scamType}</span>
                    <span className="text-slate-600 font-medium">
                      {v.reportCount} report(s) · Risk {v.riskScore}
                    </span>
                  </div>
                  <p className="text-xs text-slate-600 line-clamp-2">{v.explanation}</p>
                </div>
              ))
            )}
          </div>
        </div>
      </div>

      <div className="bg-white border border-slate-200 rounded-lg p-5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-semibold text-slate-900">Verdict History & Search</h2>
          <form onSubmit={handleSearch} className="flex flex-wrap items-center gap-2">
            <input
              type="text"
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Search keyword..."
              className="rounded-md border border-slate-300 px-2.5 py-1.5 text-sm w-44"
            />
            <select
              value={scamFilter}
              onChange={(e) => setScamFilter(e.target.value)}
              className="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm"
            >
              <option value="">All</option>
              <option value="true">Scams only</option>
              <option value="false">Safe only</option>
            </select>
            <input
              type="number"
              min={0}
              max={100}
              value={minRisk}
              onChange={(e) => setMinRisk(e.target.value)}
              placeholder="Min risk"
              className="rounded-md border border-slate-300 px-2.5 py-1.5 text-sm w-24"
            />
            <button
              type="submit"
              className="px-3 py-1.5 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
            >
              Filter
            </button>
          </form>
        </div>

        <div className="overflow-x-auto border border-slate-200 rounded-md">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-3 py-2 font-medium">Type</th>
                <th className="px-3 py-2 font-medium">Risk</th>
                <th className="px-3 py-2 font-medium">Threat DB</th>
                <th className="px-3 py-2 font-medium">Reports</th>
                <th className="px-3 py-2 font-medium">Explanation</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {verdicts.map((v) => (
                <tr key={v.id}>
                  <td className="px-3 py-2 text-xs font-medium text-slate-900 whitespace-nowrap">
                    {v.scamType}
                  </td>
                  <td className="px-3 py-2 text-xs font-semibold tabular-nums">
                    <span className={v.scam ? 'text-red-600' : 'text-emerald-600'}>
                      {v.riskScore}/100
                    </span>
                  </td>
                  <td className="px-3 py-2 text-xs">{v.threatDbMatch ? 'Match' : '—'}</td>
                  <td className="px-3 py-2 text-xs tabular-nums">{v.reportCount}</td>
                  <td className="px-3 py-2 text-xs text-slate-600 max-w-md truncate">{v.explanation}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
