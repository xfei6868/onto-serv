import { useEffect, useState } from 'react';
import { properties } from '../../api/client';
import type { DataType, PropertyResponse } from '../../types/ontology';

interface Props {
  onClose: () => void;
}

const DATA_TYPES: DataType[] = ['STRING', 'INT', 'DATE', 'ENUM', 'ARRAY', 'STRUCT'];

export default function PropertyRegistry({ onClose }: Props) {
  const [items, setItems] = useState<PropertyResponse[]>([]);
  const [selected, setSelected] = useState<PropertyResponse | null>(null);
  const [id, setId] = useState('');
  const [name, setName] = useState('');
  const [dataType, setDataType] = useState<DataType>('STRING');
  const [rules, setRules] = useState('{}');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await properties.list({ size: 1000 });
      setItems(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load properties');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const reset = () => {
    setSelected(null);
    setId('');
    setName('');
    setDataType('STRING');
    setRules('{}');
  };

  const edit = (item: PropertyResponse) => {
    setSelected(item);
    setId(item.id);
    setName(item.name);
    setDataType(item.dataType);
    setRules(JSON.stringify(item.validationRules ?? {}, null, 2));
  };

  const save = async () => {
    setError(null);
    let validationRules: Record<string, unknown>;
    try {
      validationRules = rules.trim() ? JSON.parse(rules) : {};
    } catch {
      setError('Validation rules must be valid JSON');
      return;
    }
    setLoading(true);
    try {
      if (selected) {
        await properties.update(selected.id, { name, validationRules });
      } else {
        await properties.create({ id, name, dataType, validationRules });
      }
      reset();
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Save failed');
    } finally {
      setLoading(false);
    }
  };

  const remove = async (item: PropertyResponse) => {
    if (!confirm(`Delete Property "${item.id}"?`)) return;
    setLoading(true);
    setError(null);
    try {
      await properties.delete(item.id);
      if (selected?.id === item.id) reset();
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/30 flex items-center justify-center z-50">
      <div className="w-[860px] max-h-[86vh] bg-white border border-slate-200 rounded-lg shadow-xl flex flex-col">
        <div className="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-800">Shared Property Registry</h2>
            <p className="text-xs text-slate-400">Reusable field definitions only. One-off object fields are added locally in the ObjectType inspector.</p>
          </div>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-600 text-xl leading-none">×</button>
        </div>

        <div className="p-5 grid grid-cols-[1fr_300px] gap-5 overflow-hidden">
          <div className="border border-slate-200 rounded-lg overflow-y-auto max-h-[62vh]">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 text-xs text-slate-500 sticky top-0">
                <tr>
                  <th className="text-left px-3 py-2 font-medium">ID</th>
                  <th className="text-left px-3 py-2 font-medium">Name</th>
                  <th className="text-left px-3 py-2 font-medium">Type</th>
                  <th className="text-left px-3 py-2 font-medium">Refs</th>
                  <th className="px-3 py-2" />
                </tr>
              </thead>
              <tbody>
                {items.map(item => (
                  <tr key={item.id} className="border-t border-slate-100 hover:bg-slate-50">
                    <td className="px-3 py-2 font-mono text-xs text-slate-500">{item.id}</td>
                    <td className="px-3 py-2 text-slate-800">{item.name}</td>
                    <td className="px-3 py-2 text-xs text-slate-500">{item.dataType}</td>
                    <td className="px-3 py-2 text-xs text-slate-500">{item.refCount}</td>
                    <td className="px-3 py-2 text-right space-x-2">
                      <button onClick={() => edit(item)} className="text-xs text-blue-500 hover:text-blue-600">Edit</button>
                      <button onClick={() => remove(item)} className="text-xs text-red-500 hover:text-red-600">Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="border border-slate-200 rounded-lg p-3 h-fit">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-semibold text-slate-700">{selected ? 'Edit Property' : 'New Property'}</h3>
              {selected && <button onClick={reset} className="text-xs text-slate-500 hover:text-slate-700">New</button>}
            </div>
            {error && <div className="mb-2 text-xs text-red-500">{error}</div>}
            <div className="space-y-3">
              <input
                value={id}
                onChange={e => setId(e.target.value)}
                disabled={!!selected}
                placeholder="id"
                className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm disabled:bg-slate-50 focus:outline-none focus:border-blue-400"
              />
              <input
                value={name}
                onChange={e => setName(e.target.value)}
                placeholder="Name"
                className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
              />
              <select
                value={dataType}
                onChange={e => setDataType(e.target.value as DataType)}
                disabled={!!selected}
                className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm bg-white disabled:bg-slate-50 focus:outline-none focus:border-blue-400"
              >
                {DATA_TYPES.map(type => <option key={type} value={type}>{type}</option>)}
              </select>
              <textarea
                value={rules}
                onChange={e => setRules(e.target.value)}
                rows={8}
                className="w-full font-mono border border-slate-300 rounded px-2 py-1.5 text-xs focus:outline-none focus:border-blue-400 resize-none"
              />
              <button
                onClick={save}
                disabled={loading || !id.trim() || !name.trim()}
                className="w-full py-1.5 bg-blue-500 text-white text-sm rounded hover:bg-blue-600 disabled:opacity-50"
              >
                Save
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
