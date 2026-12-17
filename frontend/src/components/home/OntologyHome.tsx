import { useEffect, useState } from 'react';
import { ontology } from '../../api/client';
import type { OntologyResponse } from '../../types/ontology';

interface Props {
  currentOntologyId: string;
  onOpen: (item: OntologyResponse) => void;
}

export default function OntologyHome({ currentOntologyId, onOpen }: Props) {
  const [items, setItems] = useState<OntologyResponse[]>([]);
  const [newId, setNewId] = useState('');
  const [newName, setNewName] = useState('');
  const [newDescription, setNewDescription] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const next = await ontology.list();
      setItems(next.sort((a, b) => a.name.localeCompare(b.name)));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load ontologies');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const createOntology = async () => {
    if (!newId.trim() || !newName.trim()) return;
    setLoading(true);
    setError('');
    try {
      const created = await ontology.create({
        id: newId.trim(),
        name: newName.trim(),
        description: newDescription.trim() || undefined,
      });
      setItems(prev => [...prev, created].sort((a, b) => a.name.localeCompare(b.name)));
      setNewId('');
      setNewName('');
      setNewDescription('');
      onOpen(created);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create failed');
    } finally {
      setLoading(false);
    }
  };

  const deleteOntology = async (id: string) => {
    if (!confirm(`Delete ontology "${id}" and every definition under it?`)) return;
    setLoading(true);
    setError('');
    try {
      await ontology.delete(id);
      setItems(prev => prev.filter(item => item.id !== id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex h-screen w-screen flex-col bg-slate-100 text-slate-900">
      <header className="flex h-14 shrink-0 items-center justify-between border-b border-slate-200 bg-white px-5">
        <div>
          <div className="text-sm font-semibold leading-5 text-slate-900">OntoServ</div>
          <div className="text-xs leading-4 text-slate-400">Ontology Management</div>
        </div>
        <button
          onClick={load}
          disabled={loading}
          className="h-8 rounded-md border border-slate-300 px-3 text-xs text-slate-600 hover:bg-slate-50 disabled:opacity-50"
        >
          Refresh
        </button>
      </header>

      <main className="grid min-h-0 flex-1 grid-cols-[minmax(0,1fr)_340px] gap-4 overflow-hidden p-4">
        <section className="min-h-0 overflow-y-auto rounded-lg border border-slate-200 bg-white">
          <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
            <div>
              <h1 className="text-base font-semibold text-slate-800">Ontologies</h1>
              <p className="text-xs text-slate-400">Open an ontology to model object types, links, actions, shared properties, and interfaces.</p>
            </div>
            <span className="rounded border border-slate-200 bg-slate-50 px-2 py-1 text-xs text-slate-500">
              {items.length} total
            </span>
          </div>

          <div className="p-3">
            {error && <div className="mb-3 rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-600">{error}</div>}
            {loading && items.length === 0 && <div className="px-3 py-6 text-sm text-slate-400">Loading...</div>}
            {!loading && items.length === 0 && <div className="px-3 py-6 text-sm text-slate-400">No ontologies yet</div>}
            <div className="grid gap-2">
              {items.map(item => (
                <div
                  key={item.id}
                  className={`rounded-lg border p-3 ${item.id === currentOntologyId ? 'border-blue-200 bg-blue-50/60' : 'border-slate-200 bg-white'}`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <button onClick={() => onOpen(item)} className="min-w-0 flex-1 text-left">
                      <div className="flex items-center gap-2">
                        <span className="truncate text-sm font-semibold text-slate-800">{item.name}</span>
                        {item.id === currentOntologyId && (
                          <span className="rounded bg-blue-100 px-1.5 py-0.5 text-[10px] font-medium text-blue-700">last opened</span>
                        )}
                      </div>
                      <div className="mt-0.5 truncate font-mono text-xs text-slate-400">{item.id}</div>
                      {item.description && <div className="mt-1 max-h-8 overflow-hidden text-xs text-slate-500">{item.description}</div>}
                    </button>
                    <div className="flex shrink-0 items-center gap-2">
                      <button
                        onClick={() => onOpen(item)}
                        className="h-7 rounded-md bg-blue-600 px-2.5 text-xs text-white hover:bg-blue-700"
                      >
                        Open
                      </button>
                      <button
                        onClick={() => deleteOntology(item.id)}
                        disabled={loading}
                        className="h-7 rounded-md border border-red-200 px-2.5 text-xs text-red-500 hover:bg-red-50 disabled:opacity-50"
                      >
                        Delete
                      </button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>

        <aside className="rounded-lg border border-slate-200 bg-white p-4">
          <h2 className="text-sm font-semibold text-slate-800">New Ontology</h2>
          <div className="mt-4 space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">ID</label>
              <input
                value={newId}
                onChange={e => setNewId(e.target.value)}
                placeholder="supply_chain"
                className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Name</label>
              <input
                value={newName}
                onChange={e => setNewName(e.target.value)}
                placeholder="Supply Chain"
                className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Description</label>
              <textarea
                value={newDescription}
                onChange={e => setNewDescription(e.target.value)}
                rows={4}
                className="w-full resize-none rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none"
              />
            </div>
            <button
              onClick={createOntology}
              disabled={loading || !newId.trim() || !newName.trim()}
              className="w-full rounded bg-blue-600 py-1.5 text-sm text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {loading ? 'Saving...' : 'Create and Open'}
            </button>
          </div>
        </aside>
      </main>
    </div>
  );
}
