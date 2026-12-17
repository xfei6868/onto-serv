import { useEffect, useState } from 'react';
import { stats } from '../../api/client';
import type { StatsResponse } from '../../types/ontology';

interface Props {
  onClose: () => void;
}

export default function StatsPanel({ onClose }: Props) {
  const [data, setData] = useState<StatsResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    stats.get().then(setData).catch(err => setError(err instanceof Error ? err.message : 'Failed to load stats'));
  }, []);

  const rows = data ? [
    ['Properties', data.propertyCount],
    ['Interfaces', data.interfaceCount],
    ['ObjectTypes', data.objectTypeCount],
    ['LinkTypes', data.linkTypeCount],
    ['ActionTypes', data.actionTypeCount],
  ] as const : [];

  return (
    <div className="fixed inset-0 bg-black/30 flex items-center justify-center z-50">
      <div className="w-[420px] bg-white border border-slate-200 rounded-lg shadow-xl">
        <div className="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <h2 className="text-base font-semibold text-slate-800">Statistics</h2>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-600 text-xl leading-none">×</button>
        </div>
        <div className="p-5">
          {error && <div className="text-xs text-red-500">{error}</div>}
          {!data && !error && <div className="text-xs text-slate-400">Loading...</div>}
          <div className="grid grid-cols-2 gap-3">
            {rows.map(([label, value]) => (
              <div key={label} className="border border-slate-200 rounded-lg p-3">
                <div className="text-xs text-slate-400">{label}</div>
                <div className="text-2xl font-semibold text-slate-800">{value}</div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
