import { useState } from 'react';
import { ontology } from '../../api/client';

interface Props {
  onClose: () => void;
  onImported: () => void;
}

export default function ImportModal({ onClose, onImported }: Props) {
  const [body, setBody] = useState('');
  const [strategy, setStrategy] = useState<'merge' | 'replace'>('merge');
  const [error, setError] = useState<string | null>(null);
  const [importing, setImporting] = useState(false);

  const runImport = async () => {
    if (!body.trim()) return;
    if (strategy === 'replace' && !confirm('Replace will clear every definition in the current ontology before importing. Continue?')) return;
    setImporting(true);
    setError(null);
    try {
      await ontology.import(body, strategy);
      onImported();
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Import failed');
    } finally {
      setImporting(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/30 flex items-center justify-center z-50">
      <div className="w-[720px] bg-white border border-slate-200 rounded-lg shadow-xl">
        <div className="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <h2 className="text-base font-semibold text-slate-800">Import Ontology</h2>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-600 text-xl leading-none">×</button>
        </div>
        <div className="p-5 space-y-3">
          {error && <div className="text-xs text-red-500">{error}</div>}
          <select value={strategy} onChange={e => setStrategy(e.target.value as 'merge' | 'replace')} className="border border-slate-300 rounded px-2 py-1.5 text-sm bg-white focus:outline-none focus:border-blue-400">
            <option value="merge">Merge</option>
            <option value="replace">Replace</option>
          </select>
          <textarea
            value={body}
            onChange={e => setBody(e.target.value)}
            rows={18}
            placeholder="Paste exported JSON or YAML here"
            className="w-full font-mono border border-slate-300 rounded px-3 py-2 text-xs focus:outline-none focus:border-blue-400 resize-none"
          />
          <div className="flex justify-end gap-2">
            <button onClick={onClose} className="px-4 py-1.5 text-sm text-slate-600 hover:bg-slate-100 rounded">Cancel</button>
            <button onClick={runImport} disabled={importing || !body.trim()} className="px-4 py-1.5 text-sm bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50">
              {importing ? 'Importing...' : 'Import'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
