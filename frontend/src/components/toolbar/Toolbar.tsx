import { useState, useCallback, useRef, useEffect } from 'react';
import { actionTypes as atApi, ontology, objectTypes as otApi } from '../../api/client';
import { useCanvasStore } from '../../store/canvas';
import { useAppStore } from '../../store/app';
import { navigate, ontologyPath } from '../../navigation';
import type { MergeProposalResponse, OntologyBranchResponse, SearchResult, TargetType } from '../../types/ontology';
import StatsPanel from '../modals/StatsPanel';
import ImportModal from '../modals/ImportModal';

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

interface Props {
  onHome: () => void;
}

export default function Toolbar({ onHome }: Props) {
  const ontologyId = useAppStore(s => s.ontologyId);
  const branchId = useAppStore(s => s.branchId);
  const setBranchId = useAppStore(s => s.setBranchId);
  const [showStats, setShowStats] = useState(false);
  const [showImport, setShowImport] = useState(false);
  const [branches, setBranches] = useState<OntologyBranchResponse[]>([]);
  const [showCreateBranch, setShowCreateBranch] = useState(false);
  const [branchNewId, setBranchNewId] = useState('');
  const [branchNewName, setBranchNewName] = useState('');
  const [branchBusy, setBranchBusy] = useState(false);
  const [proposal, setProposal] = useState<MergeProposalResponse | null>(null);
  const [showProposal, setShowProposal] = useState(false);

  // Search state
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<SearchResult[]>([]);
  const [searchOpen, setSearchOpen] = useState(false);
  const [searching, setSearching] = useState(false);
  const searchRef = useRef<HTMLDivElement>(null);
  const debounceRef = useRef<number>(0);

  // Filter state
  const tagsFilter = useCanvasStore(s => s.tagsFilter);
  const setFilters = useCanvasStore(s => s.setFilters);
  const selectNode = useCanvasStore(s => s.selectNode);

  // Create OT dialog state
  const [showCreate, setShowCreate] = useState(false);
  const [createKind, setCreateKind] = useState<'OBJECT_TYPE' | 'ACTION_TYPE'>('OBJECT_TYPE');
  const [newId, setNewId] = useState('');
  const [newName, setNewName] = useState('');
  const [newTargetType, setNewTargetType] = useState<TargetType>('OBJECT_TYPE');
  const [newTargetId, setNewTargetId] = useState('');
  const [creating, setCreating] = useState(false);
  const setGraphData = useCanvasStore(s => s.setGraphData);
  const objectTypesList = useCanvasStore(s => s.objectTypes);
  const linkTypesList = useCanvasStore(s => s.linkTypes);
  const actionTypesList = useCanvasStore(s => s.actionTypes);

  useEffect(() => {
    selectNode(null, null);
    setGraphData([], [], []);
  }, [ontologyId, branchId, selectNode, setGraphData]);

  const loadBranches = useCallback(async () => {
    try {
      const res = await ontology.listBranches();
      setBranches(res);
    } catch {
      setBranches([{ id: 'master', ontologyId, displayName: 'master', master: true }]);
    }
  }, [ontologyId]);

  useEffect(() => {
    loadBranches();
  }, [loadBranches]);

  // Close search on outside click
  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (searchRef.current && !searchRef.current.contains(e.target as Node)) {
        setSearchOpen(false);
      }
    };
    document.addEventListener('mousedown', handler);
    return () => document.removeEventListener('mousedown', handler);
  }, []);

  const doSearch = useCallback(async (q: string) => {
    if (!q.trim()) {
      setResults([]);
      setSearchOpen(false);
      return;
    }
    setSearching(true);
    try {
      const res = await ontology.search(q.trim());
      setResults(res.results);
      setSearchOpen(true);
    } catch {
      // ignore
    } finally {
      setSearching(false);
    }
  }, []);

  const onQueryChange = (value: string) => {
    setQuery(value);
    if (debounceRef.current) clearTimeout(debounceRef.current);
    debounceRef.current = setTimeout(() => doSearch(value), 250);
  };

  const onResultClick = (result: SearchResult) => {
    selectNode(result.id, result.type);
    setSearchOpen(false);
    setQuery('');
  };

  const handleExport = async () => {
    try {
      const data = await ontology.export('json');
      if (typeof data === 'string') {
        const blob = new Blob([data], { type: 'text/yaml' });
        downloadBlob(blob, 'ontology.yaml');
      } else {
        const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
        downloadBlob(blob, 'ontology.json');
      }
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Export failed');
    }
  };

  const handleBranchChange = (value: string) => {
    setBranchId(value);
    navigate(ontologyPath(ontologyId, value));
  };

  const handleCreateBranch = async () => {
    if (!branchNewId.trim() || !branchNewName.trim()) return;
    if (!/^[A-Za-z][A-Za-z0-9_-]{0,63}$/.test(branchNewId.trim())) {
      alert('Branch id must start with a letter and contain only letters, numbers, underscores, or hyphens.');
      return;
    }
    setBranchBusy(true);
    try {
      const created = await ontology.createBranch({
        id: branchNewId.trim(),
        displayName: branchNewName.trim(),
        baseBranchId: branchId,
      });
      await loadBranches();
      setShowCreateBranch(false);
      setBranchNewId('');
      setBranchNewName('');
      handleBranchChange(created.id);
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Create branch failed');
    } finally {
      setBranchBusy(false);
    }
  };

  const handleCreateProposal = async () => {
    if (branchId === 'master') return;
    setBranchBusy(true);
    try {
      const created = await ontology.createMergeProposal(branchId);
      setProposal(created);
      setShowProposal(true);
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Create proposal failed');
    } finally {
      setBranchBusy(false);
    }
  };

  const handleApplyProposal = async () => {
    if (!proposal || proposal.status !== 'READY') return;
    const ok = window.confirm(`Apply proposal #${proposal.id} to master? This will update the protected master branch.`);
    if (!ok) return;
    setBranchBusy(true);
    try {
      const applied = await ontology.applyMergeProposal(proposal.id);
      setProposal(applied);
      await loadBranches();
      setBranchId('master');
      navigate(ontologyPath(ontologyId));
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Apply proposal failed');
    } finally {
      setBranchBusy(false);
    }
  };

  const handleCreateObjectType = async () => {
    if (!newId.trim() || !newName.trim()) return;
    if (createKind === 'OBJECT_TYPE' && !/^[A-Za-z][A-Za-z0-9_]{0,63}$/.test(newId.trim())) {
      alert('English name must start with a letter and contain only letters, numbers, or underscores.');
      return;
    }
    setCreating(true);
    try {
      if (createKind === 'OBJECT_TYPE') {
        const created = await otApi.create({
          id: newId.trim(),
          displayName: newName.trim(),
        });
        setGraphData([...objectTypesList, created], linkTypesList, actionTypesList);
        selectNode(created.id, 'OBJECT_TYPE');
      } else {
        if (!newTargetId) return;
        const created = await atApi.create({
          id: newId.trim(),
          name: newName.trim(),
          targetType: newTargetType,
          targetId: newTargetId,
        });
        setGraphData(objectTypesList, linkTypesList, [...actionTypesList, created]);
        selectNode(created.id, 'ACTION_TYPE');
      }
      setShowCreate(false);
      setNewId('');
      setNewName('');
      setNewTargetId('');
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Create failed');
    } finally {
      setCreating(false);
    }
  };

  const openCreate = (kind: 'OBJECT_TYPE' | 'ACTION_TYPE') => {
    if (branchId === 'master') {
      alert('master is protected. Create or switch to a working branch before changing ontology definitions.');
      return;
    }
    setCreateKind(kind);
    setNewId('');
    setNewName('');
    setNewTargetType('OBJECT_TYPE');
    setNewTargetId(objectTypesList[0]?.id ?? '');
    setShowCreate(true);
  };

  const reloadGraph = async () => {
    const data = await ontology.graph({
      tags: tagsFilter || undefined,
    });
    setGraphData(data.objectTypes, data.linkTypes, data.actionTypes);
  };

  const targetOptions = newTargetType === 'OBJECT_TYPE'
    ? objectTypesList.map(item => ({ id: item.id, name: item.displayName }))
    : linkTypesList.map(item => ({ id: item.id, name: item.name }));

  const typeColors: Record<string, string> = {
    OBJECT_TYPE: 'text-blue-600',
    LINK_TYPE: 'text-green-600',
    ACTION_TYPE: 'text-purple-600',
  };

  return (
    <div className="flex h-12 shrink-0 items-center gap-3 border-b border-slate-200 bg-white px-3">
      <div className="flex min-w-[270px] items-center gap-2 border-r border-slate-200 pr-3">
        <button
          onClick={onHome}
          className="h-7 rounded-md border border-slate-300 px-2 text-xs text-slate-600 transition-colors hover:bg-slate-50"
        >
          Home
        </button>
        <div className="mr-1">
          <div className="max-w-[150px] truncate text-xs font-semibold leading-4 text-slate-900">{ontologyId}</div>
          <div className="text-[10px] leading-3 text-slate-400">Ontology Workbench</div>
        </div>
      </div>

      <div className="flex items-center gap-1 border-r border-slate-200 pr-3">
        <select
          value={branchId}
          onChange={event => handleBranchChange(event.target.value)}
          className="h-7 max-w-[150px] rounded-md border border-slate-300 bg-white px-2 text-xs text-slate-700 focus:border-blue-400 focus:outline-none"
          title="Ontology branch"
        >
          {branches.map(branch => (
            <option key={branch.id} value={branch.id}>{branch.displayName || branch.id}</option>
          ))}
        </select>
        <button
          onClick={() => {
            setBranchNewId('');
            setBranchNewName('');
            setShowCreateBranch(true);
          }}
          className="h-7 whitespace-nowrap rounded-md border border-slate-300 px-2 text-xs text-slate-600 transition-colors hover:bg-slate-50"
        >
          + Branch
        </button>
        {branchId !== 'master' && (
          <button
            onClick={handleCreateProposal}
            disabled={branchBusy}
            className="h-7 whitespace-nowrap rounded-md bg-slate-900 px-2 text-xs text-white transition-colors hover:bg-slate-700 disabled:opacity-50"
          >
            Proposal
          </button>
        )}
      </div>

      {/* Search */}
      <div ref={searchRef} className="relative max-w-md flex-1">
        <input
          type="text"
          value={query}
          onChange={e => onQueryChange(e.target.value)}
          placeholder="Search object types, links, actions..."
          className="h-8 w-full rounded-md border border-slate-300 px-3 text-sm focus:border-blue-400 focus:outline-none focus:ring-1 focus:ring-blue-200"
        />
        {searching && (
          <div className="absolute right-3 top-2">
            <div className="w-3 h-3 border border-slate-300 border-t-blue-500 rounded-full animate-spin" />
          </div>
        )}

        {/* Results dropdown */}
        {searchOpen && results.length > 0 && (
          <div className="absolute top-full mt-1 w-full bg-white border border-slate-200 rounded-lg shadow-lg z-50 max-h-64 overflow-y-auto">
            {results.map(r => (
              <button
                key={`${r.type}:${r.id}`}
                onClick={() => onResultClick(r)}
                className="w-full text-left px-3 py-2 hover:bg-slate-50 flex items-center gap-2 text-sm"
              >
                <span className={`text-xs font-mono ${typeColors[r.type] ?? 'text-slate-500'}`}>
                  {r.type === 'OBJECT_TYPE' ? 'OT' : r.type === 'LINK_TYPE' ? 'LT' : 'AT'}
                </span>
                <span className="text-slate-700">{r.name}</span>
                <span className="text-xs text-slate-400 ml-auto">{r.id}</span>
              </button>
            ))}
          </div>
        )}
      </div>

      {/* Filters */}
      <div className="flex items-center gap-1 border-l border-slate-200 pl-3">
        <input
          type="text"
          value={tagsFilter}
          onChange={e => setFilters('', e.target.value)}
          placeholder="tags..."
          className="h-7 w-24 rounded-md border border-slate-300 px-2 text-xs focus:border-blue-400 focus:outline-none"
        />
      </div>

      {/* Actions */}
      <div className="flex items-center gap-1 overflow-x-auto border-l border-slate-200 pl-3">
        <button
          onClick={() => openCreate('OBJECT_TYPE')}
          disabled={branchId === 'master'}
          className="h-7 whitespace-nowrap rounded-md bg-blue-600 px-2.5 text-xs text-white transition-colors hover:bg-blue-700 disabled:bg-slate-300 disabled:text-slate-500"
          title={branchId === 'master' ? 'master is protected. Create a working branch first.' : 'Create ObjectType'}
        >
          + Object
        </button>
        <button
          onClick={() => openCreate('ACTION_TYPE')}
          disabled={branchId === 'master'}
          className="h-7 whitespace-nowrap rounded-md bg-violet-600 px-2.5 text-xs text-white transition-colors hover:bg-violet-700 disabled:bg-slate-300 disabled:text-slate-500"
          title={branchId === 'master' ? 'master is protected. Create a working branch first.' : 'Create ActionType'}
        >
          + Action
        </button>
        <button
          onClick={handleExport}
          className="h-7 whitespace-nowrap rounded-md border border-slate-300 px-2.5 text-xs text-slate-600 transition-colors hover:bg-slate-50"
        >
          Export
        </button>
        <button
          onClick={() => setShowImport(true)}
          className="h-7 whitespace-nowrap rounded-md border border-slate-300 px-2.5 text-xs text-slate-600 transition-colors hover:bg-slate-50"
        >
          Import
        </button>
        <button
          onClick={() => setShowStats(true)}
          className="h-7 whitespace-nowrap rounded-md border border-slate-300 px-2.5 text-xs text-slate-600 transition-colors hover:bg-slate-50"
        >
          Stats
        </button>
      </div>

      {/* Create modal */}
      {showCreate && (
        <div className="fixed inset-0 bg-black/30 flex items-center justify-center z-50">
          <div className="bg-white rounded-xl shadow-xl p-6 w-96">
            <h3 className="text-lg font-semibold text-slate-800 mb-4">
              Create {createKind === 'OBJECT_TYPE' ? 'ObjectType' : 'ActionType'}
            </h3>
            <div className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">ID</label>
                <input
                  type="text"
                  value={newId}
                  onChange={e => setNewId(e.target.value)}
                  placeholder="e.g. user, account"
                  className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
                  onKeyDown={e => e.key === 'Enter' && handleCreateObjectType()}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">{createKind === 'OBJECT_TYPE' ? 'Display Name' : 'Name'}</label>
                <input
                  type="text"
                  value={newName}
                  onChange={e => setNewName(e.target.value)}
                  placeholder="e.g. User"
                  className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
                  onKeyDown={e => e.key === 'Enter' && handleCreateObjectType()}
                />
              </div>
              {createKind === 'ACTION_TYPE' && (
                <div className="grid grid-cols-2 gap-2">
                  <select
                    value={newTargetType}
                    onChange={e => {
                      const next = e.target.value as TargetType;
                      setNewTargetType(next);
                      setNewTargetId(next === 'OBJECT_TYPE' ? objectTypesList[0]?.id ?? '' : linkTypesList[0]?.id ?? '');
                    }}
                    className="border border-slate-300 rounded px-2 py-1.5 text-sm bg-white focus:outline-none focus:border-blue-400"
                  >
                    <option value="OBJECT_TYPE">ObjectType</option>
                    <option value="LINK_TYPE">LinkType</option>
                  </select>
                  <select
                    value={newTargetId}
                    onChange={e => setNewTargetId(e.target.value)}
                    className="border border-slate-300 rounded px-2 py-1.5 text-sm bg-white focus:outline-none focus:border-blue-400"
                  >
                    <option value="">Target</option>
                    {targetOptions.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
                  </select>
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 mt-4">
              <button
                onClick={() => setShowCreate(false)}
                className="px-4 py-1.5 text-sm text-slate-600 hover:bg-slate-100 rounded"
              >
                Cancel
              </button>
              <button
                onClick={handleCreateObjectType}
                disabled={creating || !newId.trim() || !newName.trim() || (createKind === 'ACTION_TYPE' && !newTargetId)}
                className="px-4 py-1.5 text-sm bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50"
              >
                {creating ? 'Creating...' : 'Create'}
              </button>
            </div>
          </div>
        </div>
      )}
      {showStats && <StatsPanel onClose={() => setShowStats(false)} />}
      {showImport && <ImportModal onClose={() => setShowImport(false)} onImported={reloadGraph} />}
      {showCreateBranch && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30">
          <div className="w-96 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="mb-4 text-lg font-semibold text-slate-800">Create Branch</h3>
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Branch ID</label>
                <input
                  type="text"
                  value={branchNewId}
                  onChange={event => setBranchNewId(event.target.value)}
                  placeholder="e.g. student-schema"
                  className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none"
                  onKeyDown={event => event.key === 'Enter' && handleCreateBranch()}
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Display Name</label>
                <input
                  type="text"
                  value={branchNewName}
                  onChange={event => setBranchNewName(event.target.value)}
                  placeholder="e.g. Student schema"
                  className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none"
                  onKeyDown={event => event.key === 'Enter' && handleCreateBranch()}
                />
              </div>
              <div className="rounded border border-slate-200 bg-slate-50 px-2 py-1.5 text-xs text-slate-500">
                Base branch: <span className="font-mono text-slate-700">{branchId}</span>
              </div>
            </div>
            <div className="mt-4 flex justify-end gap-2">
              <button
                onClick={() => setShowCreateBranch(false)}
                className="rounded px-4 py-1.5 text-sm text-slate-600 hover:bg-slate-100"
              >
                Cancel
              </button>
              <button
                onClick={handleCreateBranch}
                disabled={branchBusy || !branchNewId.trim() || !branchNewName.trim()}
                className="rounded bg-blue-500 px-4 py-1.5 text-sm text-white hover:bg-blue-600 disabled:opacity-50"
              >
                {branchBusy ? 'Creating...' : 'Create'}
              </button>
            </div>
          </div>
        </div>
      )}
      {showProposal && proposal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30">
          <div className="w-[560px] rounded-xl bg-white p-6 shadow-xl">
            <div className="mb-4 flex items-start justify-between gap-3">
              <div>
                <h3 className="text-lg font-semibold text-slate-800">Merge Proposal #{proposal.id}</h3>
                <div className="mt-1 text-xs text-slate-500">
                  <span className="font-mono">{proposal.sourceBranchId}</span> to <span className="font-mono">{proposal.targetBranchId}</span>
                </div>
              </div>
              <span className={`rounded px-2 py-1 text-xs font-semibold ${
                proposal.status === 'READY' ? 'bg-emerald-50 text-emerald-700' :
                  proposal.status === 'MERGED' ? 'bg-blue-50 text-blue-700' :
                    'bg-amber-50 text-amber-700'
              }`}>
                {proposal.status}
              </span>
            </div>
            <div className="overflow-hidden rounded border border-slate-200">
              <table className="w-full table-fixed border-collapse text-left text-xs">
                <thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-400">
                  <tr>
                    <th className="w-20 px-2 py-1 font-medium">Status</th>
                    <th className="w-40 px-2 py-1 font-medium">Check</th>
                    <th className="px-2 py-1 font-medium">Detail</th>
                  </tr>
                </thead>
                <tbody>
                  {proposal.checks.map(check => (
                    <tr key={check.id} className="border-t border-slate-100">
                      <td className={`px-2 py-1 font-semibold ${check.status === 'PASS' ? 'text-emerald-600' : 'text-red-600'}`}>{check.status}</td>
                      <td className="px-2 py-1 text-slate-700">{check.label}</td>
                      <td className="px-2 py-1 text-slate-500">{check.detail}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="mt-4 flex justify-end gap-2">
              <button
                onClick={() => setShowProposal(false)}
                className="rounded px-4 py-1.5 text-sm text-slate-600 hover:bg-slate-100"
              >
                Close
              </button>
              <button
                onClick={handleApplyProposal}
                disabled={branchBusy || proposal.status !== 'READY'}
                className="rounded bg-slate-900 px-4 py-1.5 text-sm text-white hover:bg-slate-700 disabled:opacity-50"
              >
                {proposal.status === 'MERGED' ? 'Applied' : 'Apply to master'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
