import { useCallback, useEffect, useState } from 'react';
import { actionTypes } from '../../api/client';
import { useCanvasStore } from '../../store/canvas';
import type { ActionParameter, TargetType } from '../../types/ontology';

export default function ActionTypeEditor() {
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const selectedNodeType = useCanvasStore(s => s.selectedNodeType);
  const objectTypesList = useCanvasStore(s => s.objectTypes);
  const linkTypesList = useCanvasStore(s => s.linkTypes);
  const actionTypesList = useCanvasStore(s => s.actionTypes);
  const selectNode = useCanvasStore(s => s.selectNode);
  const setInspectorMode = useCanvasStore(s => s.setInspectorMode);
  const setGraphData = useCanvasStore(s => s.setGraphData);

  const at = actionTypesList.find(a => a.id === selectedNodeId);

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [targetType, setTargetType] = useState<TargetType>('OBJECT_TYPE');
  const [targetId, setTargetId] = useState('');
  const [parameters, setParameters] = useState<ActionParameter[]>([]);
  const [precondition, setPrecondition] = useState('{}');
  const [effect, setEffect] = useState('{}');
  const [requiredRoles, setRequiredRoles] = useState('');
  const [saving, setSaving] = useState(false);
  const [saveStatus, setSaveStatus] = useState<'idle' | 'saved' | 'error'>('idle');
  const [error, setError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    if (at) {
      setName(at.name);
      setDescription(at.description ?? '');
      setTargetType(at.targetType);
      setTargetId(at.targetId);
      setParameters(at.parameters ?? []);
      setPrecondition(JSON.stringify(at.precondition ?? {}, null, 2));
      setEffect(JSON.stringify(at.effect ?? {}, null, 2));
      setRequiredRoles((at.requiredRoles ?? []).join(', '));
      setError(null);
      setSaveStatus('idle');
    }
  }, [selectedNodeId, at]);

  const parseJson = (value: string, label: string) => {
    if (!value.trim()) return undefined;
    try {
      return JSON.parse(value);
    } catch {
      throw new Error(`${label} must be valid JSON`);
    }
  };

  const save = useCallback(async () => {
    if (!selectedNodeId) return;
    setSaving(true);
    setSaveStatus('idle');
    setError(null);
    try {
      const updated = await actionTypes.update(selectedNodeId, {
        name,
        description: description || undefined,
        targetType,
        targetId,
        parameters: parameters.length > 0 ? parameters : undefined,
        precondition: parseJson(precondition, 'Precondition'),
        effect: parseJson(effect, 'Effect'),
        requiredRoles: requiredRoles.split(',').map(role => role.trim()).filter(Boolean),
      });
      const newATs = actionTypesList.map(a => a.id === updated.id ? updated : a);
      setGraphData(objectTypesList, linkTypesList, newATs);
      setSaveStatus('saved');
      setTimeout(() => setSaveStatus('idle'), 2000);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Save failed');
      setSaveStatus('error');
    } finally {
      setSaving(false);
    }
  }, [selectedNodeId, name, description, targetType, targetId, parameters, precondition, effect, requiredRoles, actionTypesList, objectTypesList, linkTypesList, setGraphData]);

  const deleteActionType = async () => {
    if (!selectedNodeId) return;
    if (!confirm(`Delete ActionType "${selectedNodeId}"?`)) return;
    setDeleting(true);
    try {
      await actionTypes.delete(selectedNodeId);
      setGraphData(objectTypesList, linkTypesList, actionTypesList.filter(a => a.id !== selectedNodeId));
      selectNode(null, null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    } finally {
      setDeleting(false);
    }
  };

  const addParameter = () => {
    setParameters(prev => [...prev, { name: '', propertyId: '', required: false }]);
  };

  const updateParameter = (index: number, field: keyof ActionParameter, value: unknown) => {
    setParameters(prev => prev.map((param, i) => i === index ? { ...param, [field]: value } : param));
  };

  const removeParameter = (index: number) => {
    setParameters(prev => prev.filter((_, i) => i !== index));
  };

  const targetOptions = targetType === 'OBJECT_TYPE'
    ? objectTypesList.map(item => ({ id: item.id, name: item.displayName }))
    : linkTypesList.map(item => ({ id: item.id, name: item.name }));

  if (selectedNodeType !== 'ACTION_TYPE' || !selectedNodeId) {
    return null;
  }

  return (
    <div className="flex h-full w-full flex-col bg-white">
      <div className="border-b border-slate-200 px-3 py-2">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <span className="rounded border border-violet-100 bg-violet-50 px-1.5 py-0.5 text-[10px] font-semibold text-violet-700">AT</span>
              <div className="truncate text-sm font-semibold text-slate-800">Edit ActionType</div>
            </div>
            <div className="truncate font-mono text-[11px] text-slate-400">{selectedNodeId}</div>
          </div>
          <div className="flex shrink-0 gap-1">
            <button onClick={() => setInspectorMode('view')} className="rounded border border-violet-200 px-2 py-1 text-xs text-violet-600 hover:bg-violet-50">View</button>
            <button onClick={() => selectNode(null, null)} className="rounded border border-slate-200 px-2 py-1 text-xs text-slate-500 hover:bg-slate-50">Close</button>
          </div>
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto px-3 py-2">
        {error && (
          <div className="mb-2 rounded border border-red-200 bg-red-50 px-2 py-1.5 text-xs text-red-600">{error}</div>
        )}

        <section>
          <h4 className="mb-2 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Basic Info</h4>
          <div className="space-y-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Name</label>
              <input value={name} onChange={e => setName(e.target.value)} onBlur={save} className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-violet-400 focus:outline-none" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Description</label>
              <textarea value={description} onChange={e => setDescription(e.target.value)} onBlur={save} rows={2} className="w-full resize-none rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-violet-400 focus:outline-none" />
            </div>
          </div>
        </section>

        <section className="mt-3 border-t border-slate-200 pt-3">
          <h4 className="mb-2 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Target</h4>
          <div className="grid grid-cols-2 gap-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Type</label>
              <select value={targetType} onChange={e => setTargetType(e.target.value as TargetType)} onBlur={save} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm focus:border-violet-400 focus:outline-none">
                <option value="OBJECT_TYPE">ObjectType</option>
                <option value="LINK_TYPE">LinkType</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Definition</label>
              <select value={targetId} onChange={e => setTargetId(e.target.value)} onBlur={save} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm focus:border-violet-400 focus:outline-none">
                <option value="">Select target</option>
                {targetOptions.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
              </select>
            </div>
          </div>
        </section>

        <section className="mt-3 border-t border-slate-200 pt-3">
          <div className="mb-2 flex items-center justify-between">
            <h4 className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">Parameters</h4>
            <button onClick={addParameter} className="rounded border border-violet-200 px-2 py-1 text-xs text-violet-600 hover:bg-violet-50">Add</button>
          </div>
          <div className="space-y-2">
            {parameters.length === 0 && (
              <div className="rounded border border-slate-200 px-2 py-3 text-center text-xs text-slate-400">No parameters</div>
            )}
            {parameters.map((param, i) => (
              <div key={i} className="rounded border border-slate-200 p-2">
                <div className="grid grid-cols-[1fr_1fr_auto] items-center gap-1">
                  <input value={param.name} onChange={e => updateParameter(i, 'name', e.target.value)} onBlur={save} placeholder="name" className="rounded border border-slate-300 px-2 py-1 text-xs focus:border-violet-400 focus:outline-none" />
                  <input value={param.propertyId} onChange={e => updateParameter(i, 'propertyId', e.target.value)} onBlur={save} placeholder="propertyId" className="rounded border border-slate-300 px-2 py-1 text-xs focus:border-violet-400 focus:outline-none" />
                  <button onClick={() => removeParameter(i)} className="rounded border border-red-200 px-1.5 py-1 text-xs text-red-500 hover:bg-red-50">Delete</button>
                </div>
                <label className="mt-1 flex items-center gap-1 text-xs text-slate-500">
                  <input type="checkbox" checked={param.required ?? false} onChange={e => updateParameter(i, 'required', e.target.checked)} onBlur={save} className="h-3 w-3" />
                  Required
                </label>
              </div>
            ))}
          </div>
        </section>

        <section className="mt-3 border-t border-slate-200 pt-3">
          <h4 className="mb-2 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Execution Logic</h4>
          <div className="space-y-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Precondition JSON</label>
              <textarea value={precondition} onChange={e => setPrecondition(e.target.value)} onBlur={save} rows={4} className="w-full resize-none rounded border border-slate-300 px-2 py-1.5 font-mono text-xs focus:border-violet-400 focus:outline-none" />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">Effect JSON</label>
              <textarea value={effect} onChange={e => setEffect(e.target.value)} onBlur={save} rows={4} className="w-full resize-none rounded border border-slate-300 px-2 py-1.5 font-mono text-xs focus:border-violet-400 focus:outline-none" />
            </div>
          </div>
        </section>

        <section className="mt-3 border-t border-slate-200 pt-3">
          <h4 className="mb-2 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Access</h4>
          <label className="mb-1 block text-xs font-medium text-slate-600">Required Roles</label>
          <input value={requiredRoles} onChange={e => setRequiredRoles(e.target.value)} onBlur={save} placeholder="admin, operator" className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-violet-400 focus:outline-none" />
        </section>

        <section className="mt-3 border-t border-red-100 pt-3">
          <button onClick={deleteActionType} disabled={deleting} className="w-full rounded border border-red-300 py-1.5 text-sm text-red-500 hover:bg-red-50 disabled:opacity-50">
            {deleting ? 'Deleting...' : 'Delete ActionType'}
          </button>
        </section>
      </div>

      <div className="flex items-center justify-between border-t border-slate-200 px-3 py-2">
        <div className="text-xs">
          {saveStatus === 'saved' && <span className="text-green-500">Saved</span>}
          {saveStatus === 'error' && <span className="text-red-500">Save failed</span>}
          {saving && <span className="text-slate-400">Saving...</span>}
        </div>
        <button onClick={save} disabled={saving} className="rounded bg-violet-600 px-3 py-1.5 text-sm text-white hover:bg-violet-700 disabled:opacity-50">Save</button>
      </div>
    </div>
  );
}
