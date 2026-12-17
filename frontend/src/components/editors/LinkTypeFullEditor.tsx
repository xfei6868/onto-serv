import { useEffect, useMemo, useState } from 'react';
import { linkTypes, objectTypes, properties } from '../../api/client';
import { navigate, ontologyPath } from '../../navigation';
import { useAppStore } from '../../store/app';
import type {
  Cardinality,
  DataType,
  LinkTypeResponse,
  ObjectTypeResponse,
  PropertyBinding,
  PropertyResponse,
  Semantic,
} from '../../types/ontology';
import { DATA_TYPES, PlaceholderBlock, SectionShell, normalizePropertyBindings, sharedPropertyId } from './editorUtils';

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

const SECTIONS = [
  ['basic', '基本信息'],
  ['endpoints', '端点与关系'],
  ['properties', '属性'],
  ['data', '数据'],
  ['mapping', '映射数据源'],
  ['validation', '校验'],
] as const;

export default function LinkTypeFullEditor({ ontologyId, linkTypeId }: { ontologyId: string; linkTypeId: string }) {
  const setOntologyId = useAppStore(s => s.setOntologyId);
  const branchId = useAppStore(s => s.branchId);
  const [item, setItem] = useState<LinkTypeResponse | null>(null);
  const [objects, setObjects] = useState<ObjectTypeResponse[]>([]);
  const [sharedProperties, setSharedProperties] = useState<PropertyResponse[]>([]);
  const [fields, setFields] = useState<PropertyBinding[]>([]);
  const [form, setForm] = useState({
    name: '',
    sourceObjectTypeId: '',
    targetObjectTypeId: '',
    cardinality: 'ONE_TO_MANY' as Cardinality,
    reverseName: '',
    bidirectional: true,
    semantic: 'NONE' as Semantic,
  });
  const [status, setStatus] = useState<'loading' | 'idle' | 'saving' | 'saved' | 'error'>('loading');
  const [error, setError] = useState('');

  useEffect(() => {
    setOntologyId(ontologyId);
  }, [ontologyId, setOntologyId]);

  useEffect(() => {
    let cancelled = false;
    setStatus('loading');
    Promise.all([
      linkTypes.get(linkTypeId),
      objectTypes.list({ size: 1000 }),
      properties.list({ size: 1000 }),
    ]).then(([loaded, objectPage, propPage]) => {
      if (cancelled) return;
      setItem(loaded);
      setObjects(objectPage.content);
      setSharedProperties(propPage.content);
      setFields([...(loaded.propertyBindings ?? [])].sort((a, b) => (a.position ?? 0) - (b.position ?? 0)));
      setForm({
        name: loaded.name,
        sourceObjectTypeId: loaded.sourceObjectTypeId,
        targetObjectTypeId: loaded.targetObjectTypeId,
        cardinality: loaded.cardinality,
        reverseName: loaded.reverseName ?? '',
        bidirectional: loaded.bidirectional,
        semantic: loaded.semantic,
      });
      setStatus('idle');
    }).catch(err => {
      if (cancelled) return;
      setError(err instanceof Error ? err.message : 'Load failed');
      setStatus('error');
    });
    return () => { cancelled = true; };
  }, [linkTypeId]);

  const objectNameById = useMemo(() => new Map(objects.map(object => [object.id, object.displayName])), [objects]);

  const save = async () => {
    if (branchId === 'master') {
      setError('master is protected. Create or switch to a working branch before saving changes.');
      setStatus('error');
      return;
    }
    setStatus('saving');
    setError('');
    try {
      const updated = await linkTypes.update(linkTypeId, {
        name: form.name,
        sourceObjectTypeId: form.sourceObjectTypeId,
        targetObjectTypeId: form.targetObjectTypeId,
        cardinality: form.cardinality,
        reverseName: form.reverseName || undefined,
        bidirectional: form.bidirectional,
        semantic: form.semantic,
        propertyBindings: normalizePropertyBindings(fields),
      });
      setItem(updated);
      setFields([...(updated.propertyBindings ?? [])].sort((a, b) => (a.position ?? 0) - (b.position ?? 0)));
      setStatus('saved');
      setTimeout(() => setStatus('idle'), 1600);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Save failed');
      setStatus('error');
    }
  };

  const addLocalField = () => {
    setFields(prev => [...prev, { localId: '', name: '', dataType: 'STRING', position: prev.length }]);
  };

  const addSharedField = () => {
    if (!sharedProperties[0]) return;
    setFields(prev => [...prev, { propertyId: sharedProperties[0].id, position: prev.length }]);
  };

  const updateField = (index: number, patch: Partial<PropertyBinding>) => {
    setFields(prev => prev.map((field, i) => i === index ? { ...field, ...patch } : field));
  };

  const removeField = (index: number) => {
    setFields(prev => prev.filter((_, i) => i !== index).map((field, i) => ({ ...field, position: i })));
  };

  const moveField = (index: number, delta: number) => {
    setFields(prev => {
      const target = index + delta;
      if (target < 0 || target >= prev.length) return prev;
      const next = [...prev];
      const [field] = next.splice(index, 1);
      next.splice(target, 0, field);
      return next.map((item, i) => ({ ...item, position: i }));
    });
  };

  if (status === 'loading') {
    return <div className="flex h-screen items-center justify-center bg-slate-100 text-sm text-slate-500">Loading LinkType...</div>;
  }

  if (!item) {
    return <div className="flex h-screen items-center justify-center bg-slate-100 text-sm text-red-500">{error || 'LinkType not found'}</div>;
  }

  return (
    <div className="flex h-screen flex-col bg-slate-100 text-slate-900">
      <header className="flex h-12 shrink-0 items-center justify-between border-b border-slate-200 bg-white px-4">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <span className="rounded border border-emerald-100 bg-emerald-50 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-700">LT</span>
            <h1 className="truncate text-sm font-semibold">LinkType 全局编辑</h1>
            <span className="font-mono text-xs text-slate-400">{linkTypeId}</span>
          </div>
          <div className="text-[11px] text-slate-400">Ontology / {ontologyId}</div>
        </div>
        <div className="flex items-center gap-2">
          {error && <span className="max-w-[360px] truncate text-xs text-red-500">{error}</span>}
          {status === 'saved' && <span className="text-xs text-green-600">Saved</span>}
          {status === 'saving' && <span className="text-xs text-slate-400">Saving...</span>}
          <button onClick={() => navigate(ontologyPath(ontologyId, branchId))} className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50">Back</button>
          <button onClick={save} disabled={status === 'saving' || branchId === 'master'} title={branchId === 'master' ? 'master is protected. Save from a working branch.' : 'Save changes'} className="rounded bg-emerald-600 px-3 py-1.5 text-sm text-white hover:bg-emerald-700 disabled:opacity-50">Save</button>
        </div>
      </header>

      <div className="flex min-h-0 flex-1">
        <aside className="w-56 shrink-0 border-r border-slate-200 bg-white px-3 py-3">
          <div className="mb-2 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Sections</div>
          <div className="space-y-1">
            {SECTIONS.map(([id, label]) => (
              <a key={id} href={`#${id}`} className="block rounded px-2 py-1.5 text-xs text-slate-600 hover:bg-slate-100">{label}</a>
            ))}
          </div>
        </aside>

        <main className="min-w-0 flex-1 overflow-y-auto">
          <SectionShell id="basic" title="基本信息" kicker="名称、反向名称、方向和语义">
            <div className="grid grid-cols-4 gap-3">
              <div className="col-span-2">
                <label className="mb-1 block text-xs font-medium text-slate-600">名称</label>
                <input value={form.name} onChange={e => setForm(prev => ({ ...prev, name: e.target.value }))} className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-emerald-400 focus:outline-none" />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">反向名称</label>
                <input value={form.reverseName} onChange={e => setForm(prev => ({ ...prev, reverseName: e.target.value }))} className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-emerald-400 focus:outline-none" />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">语义</label>
                <select value={form.semantic} onChange={e => setForm(prev => ({ ...prev, semantic: e.target.value as Semantic }))} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm">
                  {SEMANTIC_OPTIONS.map(option => <option key={option.value} value={option.value}>{option.label}</option>)}
                </select>
              </div>
            </div>
          </SectionShell>

          <SectionShell id="endpoints" title="端点与关系" kicker="源 ObjectType、目标 ObjectType、基数和方向">
            <div className="grid grid-cols-[1fr_120px_1fr_160px] items-end gap-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Source ObjectType</label>
                <select value={form.sourceObjectTypeId} onChange={e => setForm(prev => ({ ...prev, sourceObjectTypeId: e.target.value }))} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm">
                  {objects.map(object => <option key={object.id} value={object.id}>{object.displayName} ({object.id})</option>)}
                </select>
              </div>
              <div className="rounded border border-emerald-100 bg-emerald-50 px-2 py-1.5 text-center text-xs font-semibold text-emerald-700">
                {form.cardinality === 'ONE_TO_ONE' ? '1:1' : form.cardinality === 'ONE_TO_MANY' ? '1:N' : 'N:M'}
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Target ObjectType</label>
                <select value={form.targetObjectTypeId} onChange={e => setForm(prev => ({ ...prev, targetObjectTypeId: e.target.value }))} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm">
                  {objects.map(object => <option key={object.id} value={object.id}>{object.displayName} ({object.id})</option>)}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Cardinality</label>
                <select value={form.cardinality} onChange={e => setForm(prev => ({ ...prev, cardinality: e.target.value as Cardinality }))} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm">
                  {CARDINALITY_OPTIONS.map(option => <option key={option.value} value={option.value}>{option.label}</option>)}
                </select>
              </div>
            </div>
            <label className="mt-3 flex items-center gap-2 text-xs text-slate-600">
              <input type="checkbox" checked={form.bidirectional} onChange={e => setForm(prev => ({ ...prev, bidirectional: e.target.checked }))} />
              Bidirectional
            </label>
            <div className="mt-2 text-xs text-slate-400">
              {objectNameById.get(form.sourceObjectTypeId) || form.sourceObjectTypeId} {'->'} {objectNameById.get(form.targetObjectTypeId) || form.targetObjectTypeId}
            </div>
          </SectionShell>

          <SectionShell id="properties" title="属性" kicker="LinkType 自身携带的字段，例如关系时间、权重、来源等">
            <div className="mb-2 flex items-center justify-between">
              <div className="text-xs text-slate-400">{fields.length} fields ordered by position</div>
              <div className="flex gap-1">
                <button onClick={addLocalField} className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50">Add field</button>
                <button onClick={addSharedField} disabled={sharedProperties.length === 0} className="rounded border border-emerald-200 px-2 py-1 text-xs text-emerald-600 hover:bg-emerald-50 disabled:opacity-40">Use shared</button>
              </div>
            </div>
            <div className="overflow-hidden rounded border border-slate-200">
              <table className="w-full table-fixed text-left text-xs">
                <thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-400">
                  <tr>
                    <th className="w-14 px-2 py-1">Pos</th>
                    <th className="px-2 py-1">ID / Property</th>
                    <th className="px-2 py-1">Name</th>
                    <th className="w-28 px-2 py-1">Type</th>
                    <th className="w-32 px-2 py-1">Flags</th>
                    <th className="w-28 px-2 py-1">Ops</th>
                  </tr>
                </thead>
                <tbody>
                  {fields.map((field, index) => {
                    const propertyId = sharedPropertyId(field);
                    const shared = propertyId ? sharedProperties.find(prop => prop.id === propertyId) : undefined;
                    const type = propertyId ? shared?.dataType : field.dataType;
                    return (
                      <tr key={`link-field-row-${index}`} className="border-t border-slate-100">
                        <td className="px-2 py-1 font-mono text-[11px] text-slate-400">{index + 1}</td>
                        <td className="px-2 py-1">
                          {propertyId ? (
                            <select value={propertyId} onChange={e => updateField(index, { propertyId: e.target.value })} className="w-full rounded border border-slate-300 bg-white px-2 py-1 text-xs">
                              {sharedProperties.map(prop => <option key={prop.id} value={prop.id}>{prop.id}</option>)}
                            </select>
                          ) : (
                            <input value={field.localId ?? ''} placeholder="link_field" onChange={e => updateField(index, { localId: e.target.value })} className="w-full rounded border border-slate-300 px-2 py-1 text-xs" />
                          )}
                        </td>
                        <td className="px-2 py-1"><input disabled={Boolean(propertyId)} value={field.name ?? shared?.name ?? ''} placeholder={propertyId ? '' : 'Field name'} onChange={e => updateField(index, { name: e.target.value })} className="w-full rounded border border-slate-300 px-2 py-1 text-xs disabled:bg-slate-50" /></td>
                        <td className="px-2 py-1">
                          <select disabled={Boolean(propertyId)} value={type ?? 'STRING'} onChange={e => updateField(index, { dataType: e.target.value as DataType })} className="w-full rounded border border-slate-300 bg-white px-1 py-1 text-xs disabled:bg-slate-50">
                            {DATA_TYPES.map(dataType => <option key={dataType} value={dataType}>{dataType}</option>)}
                          </select>
                        </td>
                        <td className="px-2 py-1">
                          <div className="flex flex-wrap gap-2">
                            <label className="flex items-center gap-1"><input type="checkbox" checked={field.overrideRequired ?? false} onChange={e => updateField(index, { overrideRequired: e.target.checked })} />非空</label>
                            <label className="flex items-center gap-1"><input type="checkbox" checked={field.overrideIndex ?? false} onChange={e => updateField(index, { overrideIndex: e.target.checked })} />索引</label>
                          </div>
                        </td>
                        <td className="px-2 py-1">
                          <div className="flex gap-1">
                            <button onClick={() => moveField(index, -1)} className="text-slate-400 hover:text-slate-700">Up</button>
                            <button onClick={() => moveField(index, 1)} className="text-slate-400 hover:text-slate-700">Down</button>
                            <button onClick={() => removeField(index)} className="text-red-500">Del</button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                  {fields.length === 0 && <tr><td colSpan={6} className="px-2 py-6 text-center text-slate-400">No link fields</td></tr>}
                </tbody>
              </table>
            </div>
          </SectionShell>

          <SectionShell id="data" title="数据" kicker="未来用于查看关系实例、分布和抽样">
            <PlaceholderBlock title="Link data preview not connected" text="后端当前还没有 LinkType 关系实例查询接口。这里先保留关系数据预览、基数分布和异常关系检查区域。" />
          </SectionShell>

          <SectionShell id="mapping" title="映射数据源" kicker="未来用于配置关系表、外键、事件流或 API 到 LinkType 的映射">
            <PlaceholderBlock title="Mapping source model pending" text="当前模型里还没有 LinkType 数据源映射 DTO/API。这里预留 source/target key 映射、关系字段映射、同步策略和血缘分析。" />
          </SectionShell>

          <SectionShell id="validation" title="校验" kicker="完整度和后端保存错误">
            <div className="grid grid-cols-4 gap-2 text-xs">
              <div className={form.name ? 'rounded border border-green-100 bg-green-50 px-2 py-1 text-green-700' : 'rounded border border-amber-100 bg-amber-50 px-2 py-1 text-amber-700'}>名称</div>
              <div className={form.sourceObjectTypeId ? 'rounded border border-green-100 bg-green-50 px-2 py-1 text-green-700' : 'rounded border border-amber-100 bg-amber-50 px-2 py-1 text-amber-700'}>Source</div>
              <div className={form.targetObjectTypeId ? 'rounded border border-green-100 bg-green-50 px-2 py-1 text-green-700' : 'rounded border border-amber-100 bg-amber-50 px-2 py-1 text-amber-700'}>Target</div>
              <div className={form.sourceObjectTypeId !== form.targetObjectTypeId ? 'rounded border border-green-100 bg-green-50 px-2 py-1 text-green-700' : 'rounded border border-amber-100 bg-amber-50 px-2 py-1 text-amber-700'}>端点不同</div>
            </div>
          </SectionShell>
        </main>
      </div>
    </div>
  );
}
