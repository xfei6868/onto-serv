import { useEffect, useState } from 'react';
import { snapshots } from '../../api/client';
import type { SnapshotResponse } from '../../types/ontology';

interface Props {
  onClose: () => void;
}

export default function SnapshotManager({ onClose }: Props) {
  const [items, setItems] = useState<SnapshotResponse[]>([]);
  const [versionLabel, setVersionLabel] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      setItems(await snapshots.list());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load snapshots');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const createSnapshot = async () => {
    if (!versionLabel.trim()) return;
    setLoading(true);
    setError(null);
    try {
      await snapshots.create({ versionLabel: versionLabel.trim(), description: description.trim() || undefined });
      setVersionLabel('');
      setDescription('');
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/30 flex items-center justify-center z-50">
      <div className="w-[720px] max-h-[86vh] bg-white border border-slate-200 rounded-lg shadow-xl flex flex-col">
        <div className="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <h2 className="text-base font-semibold text-slate-800">Snapshots</h2>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-600 text-xl leading-none">×</button>
        </div>
        <div className="p-5 grid grid-cols-[1fr_260px] gap-5 overflow-y-auto">
          <div className="space-y-2">
            {error && <div className="text-xs text-red-500">{error}</div>}
            {loading && <div className="text-xs text-slate-400">Loading...</div>}
            {items.map(item => (
              <div key={item.id} className="border border-slate-200 rounded-lg p-3">
                <div className="flex justify-between gap-3">
                  <div>
                    <div className="text-sm font-medium text-slate-800">{item.versionLabel}</div>
                    {item.description && <div className="text-xs text-slate-500 mt-1">{item.description}</div>}
                  </div>
                  <div className="text-xs text-slate-400 whitespace-nowrap">{new Date(item.createdAt).toLocaleString()}</div>
                </div>
                <div className="text-xs text-slate-400 mt-2">
                  {item.data.objectTypes.length} objects, {item.data.linkTypes.length} links, {item.data.actionTypes.length} actions
                </div>
              </div>
            ))}
          </div>
          <div className="border border-slate-200 rounded-lg p-3 h-fit">
            <h3 className="text-sm font-semibold text-slate-700 mb-3">Create Snapshot</h3>
            <div className="space-y-3">
              <input value={versionLabel} onChange={e => setVersionLabel(e.target.value)} placeholder="version label" className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400" />
              <textarea value={description} onChange={e => setDescription(e.target.value)} rows={3} placeholder="Description" className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400 resize-none" />
              <button onClick={createSnapshot} disabled={loading || !versionLabel.trim()} className="w-full py-1.5 bg-blue-500 text-white text-sm rounded hover:bg-blue-600 disabled:opacity-50">Create</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
