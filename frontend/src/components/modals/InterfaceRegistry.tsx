import { useEffect, useState } from 'react';
import { interfaces, properties } from '../../api/client';
import type { InterfaceResponse, PropertyResponse } from '../../types/ontology';

interface Props {
  onClose: () => void;
}

export default function InterfaceRegistry({ onClose }: Props) {
  const [items, setItems] = useState<InterfaceResponse[]>([]);
  const [propertyItems, setPropertyItems] = useState<PropertyResponse[]>([]);
  const [selected, setSelected] = useState<InterfaceResponse | null>(null);
  const [id, setId] = useState('');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [parentInterfaceId, setParentInterfaceId] = useState('');
  const [requiredPropertyIds, setRequiredPropertyIds] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [ifaceRes, propRes] = await Promise.all([
        interfaces.list({ size: 1000 }),
        properties.list({ size: 1000 }),
      ]);
      setItems(ifaceRes.content);
      setPropertyItems(propRes.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load interfaces');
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
    setDescription('');
    setParentInterfaceId('');
    setRequiredPropertyIds('');
  };

  const edit = (item: InterfaceResponse) => {
    setSelected(item);
    setId(item.id);
    setName(item.name);
    setDescription(item.description ?? '');
    setParentInterfaceId(item.parentInterfaceId ?? '');
    setRequiredPropertyIds((item.requiredPropertyIds ?? []).join(', '));
  };

  const parsedPropertyIds = () => requiredPropertyIds.split(',').map(v => v.trim()).filter(Boolean);

  const save = async () => {
    setLoading(true);
    setError(null);
    try {
      const payload = {
        name,
        description: description || undefined,
        parentInterfaceId: parentInterfaceId || undefined,
        requiredPropertyIds: parsedPropertyIds(),
      };
      if (selected) {
        await interfaces.update(selected.id, payload);
      } else {
        await interfaces.create({ id, ...payload });
      }
      reset();
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Save failed');
    } finally {
      setLoading(false);
    }
  };

  const remove = async (item: InterfaceResponse) => {
    if (!confirm(`Delete Interface "${item.id}"?`)) return;
    setLoading(true);
    setError(null);
    try {
      await interfaces.delete(item.id);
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
      <div className="w-[900px] max-h-[86vh] bg-white border border-slate-200 rounded-lg shadow-xl flex flex-col">
        <div className="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-800">Interface Registry</h2>
            <p className="text-xs text-slate-400">Reusable bundles of shared properties for ObjectTypes that implement the same contract.</p>
          </div>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-600 text-xl leading-none">×</button>
        </div>

        <div className="p-5 grid grid-cols-[1fr_320px] gap-5 overflow-hidden">
          <div className="border border-slate-200 rounded-lg overflow-y-auto max-h-[62vh]">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 text-xs text-slate-500 sticky top-0">
                <tr>
                  <th className="text-left px-3 py-2 font-medium">ID</th>
                  <th className="text-left px-3 py-2 font-medium">Name</th>
                  <th className="text-left px-3 py-2 font-medium">Properties</th>
                  <th className="text-left px-3 py-2 font-medium">Refs</th>
                  <th className="px-3 py-2" />
                </tr>
              </thead>
              <tbody>
                {items.map(item => (
                  <tr key={item.id} className="border-t border-slate-100 hover:bg-slate-50">
                    <td className="px-3 py-2 font-mono text-xs text-slate-500">{item.id}</td>
                    <td className="px-3 py-2 text-slate-800">{item.name}</td>
                    <td className="px-3 py-2 text-xs text-slate-500">{item.expandedRequiredPropertyIds.length}</td>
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
              <h3 className="text-sm font-semibold text-slate-700">{selected ? 'Edit Interface' : 'New Interface'}</h3>
              {selected && <button onClick={reset} className="text-xs text-slate-500 hover:text-slate-700">New</button>}
            </div>
            {error && <div className="mb-2 text-xs text-red-500">{error}</div>}
            <div className="space-y-3">
              <input value={id} onChange={e => setId(e.target.value)} disabled={!!selected} placeholder="id" className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm disabled:bg-slate-50 focus:outline-none focus:border-blue-400" />
              <input value={name} onChange={e => setName(e.target.value)} placeholder="Name" className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400" />
              <textarea value={description} onChange={e => setDescription(e.target.value)} rows={2} placeholder="Description" className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400 resize-none" />
              <select value={parentInterfaceId} onChange={e => setParentInterfaceId(e.target.value)} className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm bg-white focus:outline-none focus:border-blue-400">
                <option value="">No parent</option>
                {items.filter(item => item.id !== selected?.id).map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
              </select>
              <input
                value={requiredPropertyIds}
                onChange={e => setRequiredPropertyIds(e.target.value)}
                placeholder="property ids, comma-separated"
                list="interface-property-options"
                className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
              />
              <datalist id="interface-property-options">
                {propertyItems.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
              </datalist>
              <button onClick={save} disabled={loading || !id.trim() || !name.trim()} className="w-full py-1.5 bg-blue-500 text-white text-sm rounded hover:bg-blue-600 disabled:opacity-50">Save</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
