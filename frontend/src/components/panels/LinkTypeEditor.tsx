import { useState, useEffect, useCallback, useRef } from 'react';
import { linkTypes, properties } from '../../api/client';
import { useCanvasStore } from '../../store/canvas';
import type { DataType, PropertyBinding, Cardinality, Semantic, PropertyResponse } from '../../types/ontology';

const CARDINALITY_OPTIONS: { value: Cardinality; label: string }[] = [
  { value: 'ONE_TO_ONE', label: '1:1' },
  { value: 'ONE_TO_MANY', label: '1:N' },
  { value: 'MANY_TO_MANY', label: 'N:M' },
];

const SEMANTIC_OPTIONS: { value: Semantic; label: string }[] = [
  { value: 'NONE', label: 'None' },
  { value: 'AGGREGATION', label: 'Aggregation' },
  { value: 'COMPOSITION', label: 'Composition' },
];

const DATA_TYPES: DataType[] = ['STRING', 'INT', 'DATE', 'ENUM', 'ARRAY', 'STRUCT'];

function normalizePropertyBindings(bindings: PropertyBinding[]): PropertyBinding[] {
  return bindings
    .map((binding): PropertyBinding | null => {
      const propertyId = typeof binding.propertyId === 'string' ? binding.propertyId.trim() : '';
      if (propertyId) {
        return { ...binding, propertyId, localId: undefined, name: undefined, dataType: undefined, validationRules: undefined };
      }
      return { ...binding, propertyId: undefined };
    })
    .filter((binding): binding is PropertyBinding => binding !== null);
}

export default function LinkTypeEditor() {
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const selectedNodeType = useCanvasStore(s => s.selectedNodeType);
  const linkTypesList = useCanvasStore(s => s.linkTypes);
  const objectTypesList = useCanvasStore(s => s.objectTypes);
  const actionTypesList = useCanvasStore(s => s.actionTypes);
  const selectNode = useCanvasStore(s => s.selectNode);
  const setInspectorMode = useCanvasStore(s => s.setInspectorMode);
  const setGraphData = useCanvasStore(s => s.setGraphData);

  const lt = linkTypesList.find(l => l.id === selectedNodeId);

  const [name, setName] = useState('');
  const [cardinality, setCardinality] = useState<Cardinality>('ONE_TO_MANY');
  const [reverseName, setReverseName] = useState('');
  const [bidirectional, setBidirectional] = useState(true);
  const [semantic, setSemantic] = useState<Semantic>('NONE');
  const [propertyBindings, setPropertyBindings] = useState<PropertyBinding[]>([]);
  const [saving, setSaving] = useState(false);
  const [saveStatus, setSaveStatus] = useState<'idle' | 'saved' | 'error'>('idle');
  const [deleting, setDeleting] = useState(false);
  const [allProperties, setAllProperties] = useState<PropertyResponse[]>([]);
  const [propertySearchIndex, setPropertySearchIndex] = useState<number | null>(null);
  const [propertySearch, setPropertySearch] = useState('');
  const searchRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (lt) {
      setName(lt.name);
      setCardinality(lt.cardinality);
      setReverseName(lt.reverseName ?? '');
      setBidirectional(lt.bidirectional);
      setSemantic(lt.semantic);
      setPropertyBindings(lt.propertyBindings ?? []);
      setSaveStatus('idle');
    }
  }, [selectedNodeId, lt]);

  useEffect(() => {
    properties.list({ size: 1000 }).then(res => setAllProperties(res.content)).catch(() => {});
  }, []);

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (searchRef.current && !searchRef.current.contains(e.target as Node)) {
        setPropertySearchIndex(null);
      }
    };
    document.addEventListener('mousedown', handler);
    return () => document.removeEventListener('mousedown', handler);
  }, []);

  const saveBindings = useCallback(async (bindings: PropertyBinding[]) => {
    if (!selectedNodeId) return;
    setSaving(true);
    setSaveStatus('idle');
    try {
      const normalizedBindings = normalizePropertyBindings(bindings);
      const updated = await linkTypes.update(selectedNodeId, {
        name,
        cardinality,
        reverseName: reverseName || undefined,
        bidirectional,
        semantic,
        propertyBindings: normalizedBindings.length > 0 ? normalizedBindings : undefined,
      });
      setPropertyBindings(updated.propertyBindings ?? []);
      const newLTs = linkTypesList.map(l => l.id === updated.id ? updated : l);
      setGraphData(objectTypesList, newLTs, actionTypesList);
      setSaveStatus('saved');
      setTimeout(() => setSaveStatus('idle'), 2000);
    } catch {
      setSaveStatus('error');
    } finally {
      setSaving(false);
    }
  }, [selectedNodeId, name, cardinality, reverseName, bidirectional, semantic,
      objectTypesList, linkTypesList, actionTypesList, setGraphData]);

  const save = useCallback(() => saveBindings(propertyBindings), [saveBindings, propertyBindings]);

  const deleteLinkType = useCallback(async () => {
    if (!selectedNodeId) return;
    if (!confirm(`Delete LinkType "${selectedNodeId}"? This cannot be undone.`)) return;
    setDeleting(true);
    try {
      await linkTypes.delete(selectedNodeId);
      const newLTs = linkTypesList.filter(l => l.id !== selectedNodeId);
      setGraphData(objectTypesList, newLTs, actionTypesList);
      selectNode(null, null);
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Delete failed');
    } finally {
      setDeleting(false);
    }
  }, [selectedNodeId, objectTypesList, linkTypesList, actionTypesList, setGraphData, selectNode]);

  const addLocalField = () => {
    setPropertyBindings([
      ...propertyBindings,
      { localId: '', name: '', dataType: 'STRING' },
    ]);
  };

  const addSharedProperty = () => {
    if (allProperties.length === 0) return;
    setPropertyBindings([...propertyBindings, { propertyId: allProperties[0].id }]);
  };

  const updatePropertyBinding = (index: number, field: keyof PropertyBinding, value: unknown) => {
    setPropertyBindings(propertyBindings.map((pb, i) =>
      i === index ? { ...pb, [field]: value } : pb,
    ));
  };

  const removePropertyBinding = (index: number) => {
    const next = propertyBindings.filter((_, i) => i !== index);
    setPropertyBindings(next);
    void saveBindings(next);
  };

  const filteredProperties = allProperties.filter(p => {
    if (!propertySearch) return true;
    const q = propertySearch.toLowerCase();
    return p.id.toLowerCase().includes(q) || p.name.toLowerCase().includes(q);
  });

  const openPropertySearch = (index: number) => {
    setPropertySearchIndex(index);
    setPropertySearch(propertyBindings[index]?.propertyId ?? '');
  };

  const selectProperty = (propertyId: string) => {
    if (propertySearchIndex !== null) {
      setPropertyBindings(prev =>
        prev.map((pb, i) => i === propertySearchIndex ? { ...pb, propertyId } : pb),
      );
      setPropertySearchIndex(null);
      setPropertySearch('');
    }
  };

  const sourceName = objectTypesList.find(o => o.id === lt?.sourceObjectTypeId)?.displayName ?? lt?.sourceObjectTypeId;
  const targetName = objectTypesList.find(o => o.id === lt?.targetObjectTypeId)?.displayName ?? lt?.targetObjectTypeId;

  if (selectedNodeType !== 'LINK_TYPE' || !selectedNodeId) {
    return null;
  }

  return (
    <div className="flex h-full w-full flex-col bg-white">
      <div className="border-b border-slate-200 px-3 py-2">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <span className="rounded border border-emerald-100 bg-emerald-50 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-700">LT</span>
              <div className="truncate text-sm font-semibold text-slate-800">Edit LinkType</div>
            </div>
            <p className="truncate font-mono text-[11px] text-slate-400">{selectedNodeId}</p>
          </div>
          <div className="flex shrink-0 gap-1">
            <button onClick={() => setInspectorMode('view')} className="rounded border border-emerald-200 px-2 py-1 text-xs text-emerald-600 hover:bg-emerald-50">View</button>
            <button onClick={() => selectNode(null, null)} className="rounded border border-slate-200 px-2 py-1 text-xs text-slate-500 hover:bg-slate-50">Close</button>
          </div>
        </div>
      </div>

      <div className="min-h-0 flex-1 space-y-4 overflow-y-auto px-3 py-2">
        {/* name */}
        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1">Name</label>
          <input
            type="text"
            value={name}
            onChange={e => setName(e.target.value)}
            onBlur={save}
            className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
          />
        </div>

        {/* source & target (read-only) */}
        <div className="grid grid-cols-2 gap-2">
          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Source</label>
            <div className="px-2 py-1.5 text-sm bg-slate-50 border border-slate-200 rounded text-slate-600 truncate">
              {sourceName}
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-500 mb-1">Target</label>
            <div className="px-2 py-1.5 text-sm bg-slate-50 border border-slate-200 rounded text-slate-600 truncate">
              {targetName}
            </div>
          </div>
        </div>

        {/* Cardinality */}
        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1">Cardinality</label>
          <select
            value={cardinality}
            onChange={e => { setCardinality(e.target.value as Cardinality); }}
            onBlur={save}
            className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400 bg-white"
          >
            {CARDINALITY_OPTIONS.map(opt => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
        </div>

        {/* reverse name */}
        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1">Reverse Name</label>
          <input
            type="text"
            value={reverseName}
            onChange={e => setReverseName(e.target.value)}
            onBlur={save}
            className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
          />
        </div>

        {/* bidirectional */}
        <div className="flex items-center gap-2">
          <input
            type="checkbox"
            id="bidirectional"
            checked={bidirectional}
            onChange={e => { setBidirectional(e.target.checked); }}
            onBlur={save}
            className="w-3.5 h-3.5"
          />
          <label htmlFor="bidirectional" className="text-xs font-medium text-slate-600">Bidirectional</label>
        </div>

        {/* Semantic */}
        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1">Semantic</label>
          <select
            value={semantic}
            onChange={e => { setSemantic(e.target.value as Semantic); }}
            onBlur={save}
            className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400 bg-white"
          >
            {SEMANTIC_OPTIONS.map(opt => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
        </div>

        {/* Property Bindings */}
        <div>
          <div className="mb-2 flex items-center justify-between">
            <div>
              <label className="text-xs font-medium text-slate-600">Link Fields</label>
              <p className="text-[10px] text-slate-400">Add local link fields or reference shared properties.</p>
            </div>
            <div className="flex gap-1">
              <button onClick={addLocalField} className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50">+ Local</button>
              <button
                onClick={addSharedProperty}
                disabled={allProperties.length === 0}
                className="rounded border border-blue-200 px-2 py-1 text-xs text-blue-600 hover:bg-blue-50 disabled:cursor-not-allowed disabled:opacity-40"
                title={allProperties.length === 0 ? 'Create a shared property in the registry first' : 'Reference a shared property'}
              >
                + Shared
              </button>
            </div>
          </div>
          {propertyBindings.length === 0 && (
            <p className="text-xs text-slate-400 italic">No link fields defined</p>
          )}
          <div className="space-y-2" ref={searchRef}>
            {propertyBindings.map((pb, i) => (
              <div key={i} className="rounded-md border border-slate-200 bg-slate-50 p-2">
                {(() => {
                  const propertyId = typeof pb.propertyId === 'string' ? pb.propertyId.trim() : '';
                  return (
                    <>
                <div className="mb-2 flex items-center justify-between gap-2">
                  <span className={`rounded border px-1.5 py-0.5 text-[10px] font-semibold ${propertyId ? 'border-blue-100 bg-blue-50 text-blue-600' : 'border-slate-200 bg-white text-slate-500'}`}>
                    {propertyId ? 'SHARED' : 'LOCAL'}
                  </span>
                  <button onClick={() => { removePropertyBinding(i); save(); }} className="text-xs text-red-400 hover:text-red-600">Remove</button>
                </div>
                {propertyId ? (
                  <div className="relative">
                    <input
                      type="text"
                      value={propertyId}
                      onChange={e => updatePropertyBinding(i, 'propertyId', e.target.value)}
                      onFocus={() => openPropertySearch(i)}
                      onBlur={() => setTimeout(() => setPropertySearchIndex(null), 200)}
                      placeholder="Search shared property id..."
                      className="w-full rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none"
                    />
                    {propertySearchIndex === i && filteredProperties.length > 0 && (
                      <div className="absolute left-0 right-0 top-full z-20 mt-1 max-h-40 overflow-y-auto rounded-lg border border-slate-200 bg-white shadow-lg">
                        {filteredProperties.map(prop => (
                          <button
                            key={prop.id}
                            type="button"
                            onMouseDown={() => selectProperty(prop.id)}
                            className="w-full px-2 py-1.5 text-left text-xs hover:bg-slate-50"
                          >
                            <span className="font-medium text-slate-700">{prop.name}</span>
                            <span className="ml-2 text-slate-400">{prop.id}</span>
                            <span className="ml-1 text-slate-300">({prop.dataType})</span>
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                ) : (
                  <div className="grid grid-cols-[1fr_1fr_88px] gap-1">
                    <input value={pb.localId ?? ''} onChange={e => updatePropertyBinding(i, 'localId', e.target.value)} onBlur={save} placeholder="local id" className="rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none" />
                    <input value={pb.name ?? ''} onChange={e => updatePropertyBinding(i, 'name', e.target.value)} onBlur={save} placeholder="field name" className="rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none" />
                    <select value={pb.dataType ?? 'STRING'} onChange={e => updatePropertyBinding(i, 'dataType', e.target.value as DataType)} onBlur={save} className="rounded border border-slate-300 bg-white px-1 py-1 text-xs focus:border-blue-400 focus:outline-none">
                      {DATA_TYPES.map(type => <option key={type} value={type}>{type}</option>)}
                    </select>
                  </div>
                )}
                    </>
                  );
                })()}
                <label className="mt-2 flex items-center gap-1 text-xs text-slate-500">
                  <input
                    type="checkbox"
                    checked={pb.overrideRequired ?? false}
                    onChange={e => updatePropertyBinding(i, 'overrideRequired', e.target.checked)}
                    onBlur={save}
                    className="h-3 w-3"
                  />
                  required
                </label>
              </div>
            ))}
          </div>
        </div>

        <div className="border-t border-red-100 pt-3">
          <button
            onClick={deleteLinkType}
            disabled={deleting}
            className="w-full py-1.5 border border-red-300 text-red-500 text-sm rounded hover:bg-red-50 disabled:opacity-50"
          >
            {deleting ? 'Deleting...' : 'Delete LinkType'}
          </button>
        </div>
      </div>

      <div className="flex items-center justify-between border-t border-slate-200 px-3 py-2">
        <div className="text-xs">
          {saveStatus === 'saved' && <span className="text-green-500">Saved</span>}
          {saveStatus === 'error' && <span className="text-red-500">Save failed</span>}
          {saving && <span className="text-slate-400">Saving...</span>}
        </div>
        <button
          onClick={save}
          disabled={saving}
          className="rounded bg-emerald-600 px-3 py-1.5 text-sm text-white hover:bg-emerald-700 disabled:opacity-50"
        >
          Save
        </button>
      </div>
    </div>
  );
}
