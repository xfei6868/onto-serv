import { useState, useEffect, useCallback, useMemo, useRef } from 'react';
import { objectTypes, properties } from '../../api/client';
import { useCanvasStore } from '../../store/canvas';
import type { DataType, PropertyBinding, PropertyResponse, ObjectTypeLinksResponse } from '../../types/ontology';

const DATA_TYPES: DataType[] = ['STRING', 'INT', 'DATE', 'ENUM', 'ARRAY', 'STRUCT'];
const ICONS = ['□', '○', '◇', '△', '#', '@', 'A', 'T'];
const ICON_COLORS = ['#2563eb', '#059669', '#7c3aed', '#d97706', '#dc2626', '#475569'];

function normalizePropertyBindings(bindings: PropertyBinding[]): PropertyBinding[] {
  return bindings
    .map((binding): PropertyBinding | null => {
      const propertyId = typeof binding.propertyId === 'string' ? binding.propertyId.trim() : '';
      if (propertyId) {
        return propertyId
          ? {
              ...binding,
              propertyId,
              localId: undefined,
              name: undefined,
              dataType: undefined,
              validationRules: undefined,
              fullTextSearch: undefined,
              description: undefined,
            }
          : null;
      }
      return {
        ...binding,
        propertyId: undefined,
        localId: binding.localId?.trim(),
        name: binding.name?.trim(),
        description: binding.description?.trim() || undefined,
      };
    })
    .filter((binding): binding is PropertyBinding => binding !== null);
}

function fieldKey(binding: PropertyBinding) {
  return binding.propertyId || binding.localId || '';
}

function fieldLabel(binding: PropertyBinding, shared: PropertyResponse[]) {
  const propertyId = typeof binding.propertyId === 'string' ? binding.propertyId.trim() : '';
  if (propertyId) {
    const prop = shared.find(item => item.id === propertyId);
    return prop ? `${prop.name} (${prop.id})` : propertyId;
  }
  return binding.name || binding.localId || 'Untitled field';
}

export default function ObjectTypeEditor() {
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const selectedNodeType = useCanvasStore(s => s.selectedNodeType);
  const objectTypesList = useCanvasStore(s => s.objectTypes);
  const selectNode = useCanvasStore(s => s.selectNode);
  const setInspectorMode = useCanvasStore(s => s.setInspectorMode);
  const setGraphData = useCanvasStore(s => s.setGraphData);
  const linkTypesList = useCanvasStore(s => s.linkTypes);
  const actionTypesList = useCanvasStore(s => s.actionTypes);

  const ot = objectTypesList.find(o => o.id === selectedNodeId);

  const [englishName, setEnglishName] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [description, setDescription] = useState('');
  const [icon, setIcon] = useState('');
  const [iconColor, setIconColor] = useState('#2563eb');
  const [primaryKey, setPrimaryKey] = useState('');
  const [titleKey, setTitleKey] = useState('');
  const [propertyBindings, setPropertyBindings] = useState<PropertyBinding[]>([]);
  const [tags, setTags] = useState('');
  const [saving, setSaving] = useState(false);
  const [saveStatus, setSaveStatus] = useState<'idle' | 'saved' | 'error'>('idle');
  const [saveError, setSaveError] = useState('');
  const [deleting, setDeleting] = useState(false);
  const [linksData, setLinksData] = useState<ObjectTypeLinksResponse | null>(null);
  const [allProperties, setAllProperties] = useState<PropertyResponse[]>([]);
  const [propertySearchIndex, setPropertySearchIndex] = useState<number | null>(null);
  const [propertySearch, setPropertySearch] = useState('');
  const searchRef = useRef<HTMLDivElement>(null);
  const propertyBindingsRef = useRef(propertyBindings);
  propertyBindingsRef.current = propertyBindings;

  useEffect(() => {
    if (!ot) return;
    setEnglishName(ot.id);
    setDisplayName(ot.displayName);
    setDescription(ot.description ?? '');
    setIcon(ot.icon ?? '');
    setIconColor(ot.iconColor ?? '#2563eb');
    setPrimaryKey(ot.primaryKey ?? '');
    setTitleKey(ot.titleKey ?? '');
    setPropertyBindings([...(ot.propertyBindings ?? [])].sort((a, b) => (a.position ?? 0) - (b.position ?? 0)));
    setTags((ot.tags ?? []).join(', '));
    setSaveStatus('idle');
    setSaveError('');
  }, [selectedNodeId, ot]);

  useEffect(() => {
    if (selectedNodeId) {
      objectTypes.getLinks(selectedNodeId).then(setLinksData).catch(() => setLinksData(null));
    } else {
      setLinksData(null);
    }
  }, [selectedNodeId]);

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

  const fieldOptions = useMemo(() => {
    return normalizePropertyBindings(propertyBindings)
      .map(binding => ({ id: fieldKey(binding), label: fieldLabel(binding, allProperties) }))
      .filter(item => item.id);
  }, [propertyBindings, allProperties]);

  const completeness = useMemo(() => {
    const items = [
      { label: 'English name', done: Boolean(englishName.trim()) },
      { label: 'Chinese name', done: Boolean(displayName.trim()) },
      { label: 'Description', done: Boolean(description.trim()) },
      { label: 'Fields', done: fieldOptions.length > 0 },
      { label: 'Primary key', done: Boolean(primaryKey) },
      { label: 'Title key', done: Boolean(titleKey) },
    ];
    const done = items.filter(item => item.done).length;
    return { items, percent: Math.round((done / items.length) * 100) };
  }, [englishName, displayName, description, fieldOptions.length, primaryKey, titleKey]);

  const doSave = useCallback(async (bindings: PropertyBinding[]) => {
    if (!selectedNodeId) return;
    setSaving(true);
    setSaveStatus('idle');
    setSaveError('');
    try {
      const tagList = tags.split(',').map(t => t.trim()).filter(Boolean);
      const normalizedBindings = normalizePropertyBindings(bindings).map((binding, index) => ({
        ...binding,
        position: index,
      }));
      const nextPrimaryKey = primaryKey || undefined;
      const nextTitleKey = titleKey || undefined;
      const updated = await objectTypes.update(selectedNodeId, {
        id: englishName.trim(),
        displayName,
        description: description || undefined,
        icon: icon || undefined,
        iconColor: iconColor || undefined,
        propertyBindings: normalizedBindings.length > 0 ? normalizedBindings : undefined,
        primaryKey: nextPrimaryKey,
        titleKey: nextTitleKey,
        tags: tagList.length > 0 ? tagList : undefined,
      });
      const sortedBindings = [...(updated.propertyBindings ?? [])].sort((a, b) => (a.position ?? 0) - (b.position ?? 0));
      setEnglishName(updated.id);
      setPropertyBindings(sortedBindings);
      setPrimaryKey(updated.primaryKey ?? '');
      setTitleKey(updated.titleKey ?? '');
      const newOTs = objectTypesList.map(o => o.id === selectedNodeId ? updated : o);
      setGraphData(newOTs, linkTypesList, actionTypesList);
      if (updated.id !== selectedNodeId) {
        selectNode(updated.id, 'OBJECT_TYPE');
      }
      setSaveStatus('saved');
      setTimeout(() => setSaveStatus('idle'), 2000);
    } catch (err) {
      setSaveStatus('error');
      setSaveError(err instanceof Error ? err.message : 'Save failed');
    } finally {
      setSaving(false);
    }
  }, [selectedNodeId, englishName, displayName, description, icon, iconColor, primaryKey, titleKey, tags,
      objectTypesList, linkTypesList, actionTypesList, setGraphData, selectNode]);

  const doSaveRef = useRef(doSave);
  doSaveRef.current = doSave;

  const save = useCallback(() => {
    doSaveRef.current(propertyBindingsRef.current);
  }, []);

  const deleteObjectType = useCallback(async () => {
    if (!selectedNodeId) return;
    if (!confirm(`Delete ObjectType "${selectedNodeId}"? This cannot be undone.`)) return;
    setDeleting(true);
    try {
      await objectTypes.delete(selectedNodeId);
      const newOTs = objectTypesList.filter(o => o.id !== selectedNodeId);
      setGraphData(newOTs, linkTypesList, actionTypesList);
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
      { localId: '', name: '', dataType: 'STRING', position: propertyBindings.length, overrideRequired: false, overrideIndex: false },
    ]);
  };

  const addSharedProperty = () => {
    if (allProperties.length === 0) return;
    setPropertyBindings([...propertyBindings, { propertyId: allProperties[0].id, position: propertyBindings.length, overrideRequired: false, overrideIndex: false }]);
  };

  const updatePropertyBinding = (index: number, field: keyof PropertyBinding, value: unknown) => {
    setPropertyBindings(prev =>
      prev.map((pb, i) => i === index ? { ...pb, [field]: value } : pb),
    );
  };

  const movePropertyBinding = (index: number, delta: number) => {
    setPropertyBindings(prev => {
      const target = index + delta;
      if (target < 0 || target >= prev.length) return prev;
      const next = [...prev];
      const [item] = next.splice(index, 1);
      next.splice(target, 0, item);
      return next.map((binding, i) => ({ ...binding, position: i }));
    });
  };

  const removePropertyBinding = (index: number) => {
    setPropertyBindings(prev => {
      const removedKey = fieldKey(prev[index]);
      const next = prev.filter((_, i) => i !== index);
      if (removedKey === primaryKey) setPrimaryKey('');
      if (removedKey === titleKey) setTitleKey('');
      doSaveRef.current(next);
      return next;
    });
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
      setPropertyBindings(prev => {
        const next = prev.map((pb, i) =>
          i === propertySearchIndex ? { ...pb, propertyId } : pb,
        );
        doSaveRef.current(next);
        return next;
      });
      setPropertySearchIndex(null);
      setPropertySearch('');
    }
  };

  const handleLinkClick = (linkId: string) => {
    selectNode(linkId, 'LINK_TYPE');
  };

  if (selectedNodeType !== 'OBJECT_TYPE' || !selectedNodeId) {
    return null;
  }

  return (
    <div className="flex h-full w-full flex-col bg-white">
      <div className="border-b border-slate-200 px-3 py-2">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <span className="rounded border border-blue-100 bg-blue-50 px-1.5 py-0.5 text-[10px] font-semibold text-blue-700">OT</span>
              <div className="truncate text-sm font-semibold text-slate-800">Edit ObjectType</div>
            </div>
            <p className="truncate font-mono text-[11px] text-slate-400">{selectedNodeId}</p>
          </div>
          <div className="flex shrink-0 gap-1">
            <button onClick={() => setInspectorMode('view')} className="rounded border border-blue-200 px-2 py-1 text-xs text-blue-600 hover:bg-blue-50">View</button>
            <button onClick={() => selectNode(null, null)} className="rounded border border-slate-200 px-2 py-1 text-xs text-slate-500 hover:bg-slate-50">Close</button>
          </div>
        </div>
      </div>

      <div className="min-h-0 flex-1 space-y-4 overflow-y-auto px-3 py-2">
        <section className="space-y-3">
          <div className="flex items-center justify-between">
            <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Completeness</h4>
            <span className={completeness.percent === 100 ? 'text-xs font-medium text-green-600' : 'text-xs font-medium text-amber-600'}>
              {completeness.percent}%
            </span>
          </div>
          <div className="h-1.5 overflow-hidden rounded-full bg-slate-100">
            <div className="h-full bg-blue-500" style={{ width: `${completeness.percent}%` }} />
          </div>
          <div className="grid grid-cols-2 gap-1">
            {completeness.items.map(item => (
              <div key={item.label} className={`rounded border px-2 py-1 text-[11px] ${item.done ? 'border-green-100 bg-green-50 text-green-700' : 'border-amber-100 bg-amber-50 text-amber-700'}`}>
                {item.label}
              </div>
            ))}
          </div>
        </section>

        <section className="space-y-3 border-t border-slate-200 pt-3">
          <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Basic Info</h4>
          <div className="grid grid-cols-[72px_1fr] gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Icon</label>
              <div className="flex h-10 w-10 items-center justify-center rounded border border-slate-200 text-sm text-white" style={{ backgroundColor: iconColor }}>
                {icon || selectedNodeId.charAt(0).toUpperCase()}
              </div>
            </div>
            <div className="space-y-2">
              <div className="grid grid-cols-4 gap-1">
                {ICONS.map(item => (
                  <button key={item} onClick={() => setIcon(item)} onBlur={save} className={`h-7 rounded border text-xs ${icon === item ? 'border-blue-400 bg-blue-50 text-blue-700' : 'border-slate-200 text-slate-500 hover:bg-slate-50'}`}>
                    {item}
                  </button>
                ))}
              </div>
              <div className="flex gap-1">
                {ICON_COLORS.map(color => (
                  <button key={color} onClick={() => setIconColor(color)} onBlur={save} className={`h-5 w-5 rounded border ${iconColor === color ? 'border-slate-900' : 'border-slate-200'}`} style={{ backgroundColor: color }} />
                ))}
              </div>
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">English Name</label>
            <input value={englishName} onChange={e => setEnglishName(e.target.value)} onBlur={save} className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Chinese Name</label>
            <input value={displayName} onChange={e => setDisplayName(e.target.value)} onBlur={save} className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Description</label>
            <textarea value={description} onChange={e => setDescription(e.target.value)} onBlur={save} rows={2} maxLength={200} className="w-full resize-none rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Tags</label>
            <input value={tags} onChange={e => setTags(e.target.value)} onBlur={save} placeholder="crm, sales" className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
          </div>
        </section>

        <section className="space-y-3 border-t border-slate-200 pt-3">
          <div className="flex items-center justify-between">
            <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Fields</h4>
            <div className="flex gap-1">
              <button onClick={addLocalField} className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50">+ Field</button>
              <button onClick={addSharedProperty} disabled={allProperties.length === 0} className="rounded border border-blue-200 px-2 py-1 text-xs text-blue-600 hover:bg-blue-50 disabled:cursor-not-allowed disabled:opacity-40">+ Shared</button>
            </div>
          </div>
          {propertyBindings.length === 0 && <p className="text-xs italic text-slate-400">No fields configured</p>}
          <div ref={searchRef} className="space-y-2">
            {propertyBindings.map((pb, i) => {
              const propertyId = typeof pb.propertyId === 'string' ? pb.propertyId.trim() : '';
              const sharedProp = propertyId ? allProperties.find(prop => prop.id === propertyId) : undefined;
              const currentType = propertyId ? sharedProp?.dataType : pb.dataType;
              return (
                <div key={i} className="rounded-md border border-slate-200 bg-slate-50 p-2">
                  <div className="mb-2 flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-[11px] text-slate-400">#{i + 1}</span>
                      <span className={`rounded border px-1.5 py-0.5 text-[10px] font-semibold ${propertyId ? 'border-blue-100 bg-blue-50 text-blue-600' : 'border-slate-200 bg-white text-slate-500'}`}>
                        {propertyId ? 'SHARED' : 'LOCAL'}
                      </span>
                    </div>
                    <div className="flex items-center gap-1">
                      <button onClick={() => movePropertyBinding(i, -1)} disabled={i === 0} className="text-xs text-slate-400 hover:text-slate-600 disabled:opacity-30">Up</button>
                      <button onClick={() => movePropertyBinding(i, 1)} disabled={i === propertyBindings.length - 1} className="text-xs text-slate-400 hover:text-slate-600 disabled:opacity-30">Down</button>
                      <button onClick={() => removePropertyBinding(i)} className="text-xs text-red-400 hover:text-red-600">Delete</button>
                    </div>
                  </div>
                  {propertyId ? (
                    <div className="relative">
                      <input value={propertyId} onChange={e => updatePropertyBinding(i, 'propertyId', e.target.value)} onFocus={() => openPropertySearch(i)} onBlur={() => setTimeout(() => setPropertySearchIndex(null), 200)} placeholder="Search shared property id..." className="w-full rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none" />
                      {propertySearchIndex === i && filteredProperties.length > 0 && (
                        <div className="absolute left-0 right-0 top-full z-20 mt-1 max-h-40 overflow-y-auto rounded-lg border border-slate-200 bg-white shadow-lg">
                          {filteredProperties.map(prop => (
                            <button key={prop.id} type="button" onMouseDown={() => selectProperty(prop.id)} className="w-full px-2 py-1.5 text-left text-xs hover:bg-slate-50">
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
                      <input value={pb.localId ?? ''} onChange={e => updatePropertyBinding(i, 'localId', e.target.value)} onBlur={save} placeholder="field_name" className="rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none" />
                      <input value={pb.name ?? ''} onChange={e => updatePropertyBinding(i, 'name', e.target.value)} onBlur={save} placeholder="Display name" className="rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none" />
                      <select value={pb.dataType ?? 'STRING'} onChange={e => updatePropertyBinding(i, 'dataType', e.target.value as DataType)} onBlur={save} className="rounded border border-slate-300 bg-white px-1 py-1 text-xs focus:border-blue-400 focus:outline-none">
                        {DATA_TYPES.map(type => <option key={type} value={type}>{type}</option>)}
                      </select>
                    </div>
                  )}
                  <div className="mt-2 grid grid-cols-3 gap-2">
                    <label className={`flex items-center gap-1 text-xs ${currentType === 'STRING' ? 'text-slate-500' : 'text-slate-300'}`}>
                      <input type="checkbox" disabled={currentType !== 'STRING'} checked={pb.fullTextSearch ?? false} onChange={e => updatePropertyBinding(i, 'fullTextSearch', e.target.checked)} onBlur={save} className="h-3 w-3" />
                      Full text
                    </label>
                    <label className="flex items-center gap-1 text-xs text-slate-500">
                      <input type="checkbox" checked={pb.overrideRequired ?? false} onChange={e => updatePropertyBinding(i, 'overrideRequired', e.target.checked)} onBlur={save} className="h-3 w-3" />
                      Non-null
                    </label>
                    <label className="flex items-center gap-1 text-xs text-slate-500">
                      <input type="checkbox" checked={pb.overrideIndex ?? false} onChange={e => updatePropertyBinding(i, 'overrideIndex', e.target.checked)} onBlur={save} className="h-3 w-3" />
                      Indexed
                    </label>
                  </div>
                  <div className="mt-2 grid grid-cols-2 gap-1">
                    <input value={String(pb.overrideDefault ?? '')} onChange={e => updatePropertyBinding(i, 'overrideDefault', e.target.value || undefined)} onBlur={save} placeholder="Default value" className="rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none" />
                    <input value={pb.description ?? ''} onChange={e => updatePropertyBinding(i, 'description', e.target.value)} onBlur={save} placeholder="Field description" className="rounded border border-slate-300 bg-white px-2 py-1 text-xs focus:border-blue-400 focus:outline-none" />
                  </div>
                </div>
              );
            })}
          </div>
        </section>

        <section className="space-y-3 border-t border-slate-200 pt-3">
          <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Keys</h4>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Primary Key</label>
            <select value={primaryKey} onChange={e => setPrimaryKey(e.target.value)} onBlur={save} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none">
              <option value="">Select field...</option>
              {fieldOptions.map(item => <option key={item.id} value={item.id}>{item.label}</option>)}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Title Key</label>
            <select value={titleKey} onChange={e => setTitleKey(e.target.value)} onBlur={save} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none">
              <option value="">Select field...</option>
              {fieldOptions.map(item => <option key={item.id} value={item.id}>{item.label}</option>)}
            </select>
          </div>
        </section>

        {linksData && (linksData.incoming.length > 0 || linksData.outgoing.length > 0) && (
          <section className="border-t border-slate-200 pt-3">
            <h4 className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Links</h4>
            {linksData.outgoing.map(link => (
              <button key={link.id} onClick={() => handleLinkClick(link.id)} className="block w-full rounded px-2 py-1 text-left text-xs hover:bg-slate-50">
                <span className="text-slate-700">{link.name}</span>
                <span className="ml-1 text-slate-400">to {link.targetObjectTypeId}</span>
              </button>
            ))}
            {linksData.incoming.map(link => (
              <button key={link.id} onClick={() => handleLinkClick(link.id)} className="block w-full rounded px-2 py-1 text-left text-xs hover:bg-slate-50">
                <span className="text-slate-400">from {link.sourceObjectTypeId}</span>
                <span className="ml-1 text-slate-700">{link.name}</span>
              </button>
            ))}
          </section>
        )}

        <section className="border-t border-red-100 pt-3">
          <button onClick={deleteObjectType} disabled={deleting} className="w-full rounded border border-red-300 py-1.5 text-sm text-red-500 hover:bg-red-50 disabled:opacity-50">
            {deleting ? 'Deleting...' : 'Delete ObjectType'}
          </button>
        </section>
      </div>

      <div className="flex items-center justify-between border-t border-slate-200 px-3 py-2">
        <div className="min-w-0 text-xs">
          {saveStatus === 'saved' && <span className="text-green-500">Saved</span>}
          {saveStatus === 'error' && <span className="truncate text-red-500">{saveError || 'Save failed'}</span>}
          {saving && <span className="text-slate-400">Saving...</span>}
        </div>
        <button onClick={save} disabled={saving} className="rounded bg-blue-600 px-3 py-1.5 text-sm text-white hover:bg-blue-700 disabled:opacity-50">Save</button>
      </div>
    </div>
  );
}
