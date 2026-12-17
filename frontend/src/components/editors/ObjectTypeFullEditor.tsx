import { useEffect, useMemo, useState } from 'react';
import { objectTypes, properties } from '../../api/client';
import { navigate, ontologyPath } from '../../navigation';
import { useAppStore } from '../../store/app';
import type { DataType, ObjectTypeLinksResponse, ObjectTypeResponse, PropertyBinding, PropertyResponse } from '../../types/ontology';
import {
  DATA_TYPES,
  ICONS,
  ICON_COLORS,
  PlaceholderBlock,
  SectionShell,
  fieldKey,
  fieldLabel,
  normalizePropertyBindings,
  sharedPropertyId,
} from './editorUtils';

const SECTIONS = [
  ['basic', '基本信息'],
  ['properties', '属性'],
  ['links', '关联 LinkType'],
  ['data', '数据'],
  ['mapping', '映射数据源'],
  ['validation', '校验'],
] as const;

export default function ObjectTypeFullEditor({ ontologyId, objectTypeId }: { ontologyId: string; objectTypeId: string }) {
  const setOntologyId = useAppStore(s => s.setOntologyId);
  const branchId = useAppStore(s => s.branchId);
  const [item, setItem] = useState<ObjectTypeResponse | null>(null);
  const [sharedProperties, setSharedProperties] = useState<PropertyResponse[]>([]);
  const [links, setLinks] = useState<ObjectTypeLinksResponse | null>(null);
  const [fields, setFields] = useState<PropertyBinding[]>([]);
  const [form, setForm] = useState({
    id: objectTypeId,
    displayName: '',
    description: '',
    icon: '',
    iconColor: '#2563eb',
    primaryKey: '',
    titleKey: '',
    tags: '',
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
      objectTypes.get(objectTypeId),
      properties.list({ size: 1000 }),
      objectTypes.getLinks(objectTypeId).catch(() => null),
    ]).then(([loaded, props, linkData]) => {
      if (cancelled) return;
      setItem(loaded);
      setSharedProperties(props.content);
      setLinks(linkData);
      setFields([...(loaded.propertyBindings ?? [])].sort((a, b) => (a.position ?? 0) - (b.position ?? 0)));
      setForm({
        id: loaded.id,
        displayName: loaded.displayName,
        description: loaded.description ?? '',
        icon: loaded.icon ?? '',
        iconColor: loaded.iconColor ?? '#2563eb',
        primaryKey: loaded.primaryKey ?? '',
        titleKey: loaded.titleKey ?? '',
        tags: (loaded.tags ?? []).join(', '),
      });
      setStatus('idle');
    }).catch(err => {
      if (cancelled) return;
      setError(err instanceof Error ? err.message : 'Load failed');
      setStatus('error');
    });
    return () => { cancelled = true; };
  }, [objectTypeId]);

  const fieldOptions = useMemo(() => normalizePropertyBindings(fields)
    .map(binding => ({ id: fieldKey(binding), label: fieldLabel(binding, sharedProperties) }))
    .filter(item => item.id), [fields, sharedProperties]);

  const save = async () => {
    if (branchId === 'master') {
      setError('master is protected. Create or switch to a working branch before saving changes.');
      setStatus('error');
      return;
    }
    setStatus('saving');
    setError('');
    try {
      const updated = await objectTypes.update(objectTypeId, {
        id: form.id.trim(),
        displayName: form.displayName,
        description: form.description || undefined,
        icon: form.icon || undefined,
        iconColor: form.iconColor || undefined,
        propertyBindings: normalizePropertyBindings(fields),
        primaryKey: form.primaryKey || undefined,
        titleKey: form.titleKey || undefined,
        tags: form.tags.split(',').map(tag => tag.trim()).filter(Boolean),
      });
      setItem(updated);
      setFields([...(updated.propertyBindings ?? [])].sort((a, b) => (a.position ?? 0) - (b.position ?? 0)));
      setStatus('saved');
      if (updated.id !== objectTypeId) {
        navigate(`/ontologies/${encodeURIComponent(ontologyId)}/object-types/${encodeURIComponent(updated.id)}/edit${branchId !== 'master' ? `?branch=${encodeURIComponent(branchId)}` : ''}`);
      }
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
    return <div className="flex h-screen items-center justify-center bg-slate-100 text-sm text-slate-500">Loading ObjectType...</div>;
  }

  if (!item) {
    return <div className="flex h-screen items-center justify-center bg-slate-100 text-sm text-red-500">{error || 'ObjectType not found'}</div>;
  }

  return (
    <div className="flex h-screen flex-col bg-slate-100 text-slate-900">
      <header className="flex h-12 shrink-0 items-center justify-between border-b border-slate-200 bg-white px-4">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <span className="rounded border border-blue-100 bg-blue-50 px-1.5 py-0.5 text-[10px] font-semibold text-blue-700">OT</span>
            <h1 className="truncate text-sm font-semibold">ObjectType 全局编辑</h1>
            <span className="font-mono text-xs text-slate-400">{objectTypeId}</span>
          </div>
          <div className="text-[11px] text-slate-400">Ontology / {ontologyId}</div>
        </div>
        <div className="flex items-center gap-2">
          {error && <span className="max-w-[360px] truncate text-xs text-red-500">{error}</span>}
          {status === 'saved' && <span className="text-xs text-green-600">Saved</span>}
          {status === 'saving' && <span className="text-xs text-slate-400">Saving...</span>}
          <button onClick={() => navigate(ontologyPath(ontologyId, branchId))} className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50">Back</button>
          <button onClick={save} disabled={status === 'saving' || branchId === 'master'} title={branchId === 'master' ? 'master is protected. Save from a working branch.' : 'Save changes'} className="rounded bg-blue-600 px-3 py-1.5 text-sm text-white hover:bg-blue-700 disabled:opacity-50">Save</button>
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
          <SectionShell id="basic" title="基本信息" kicker="英文名称、中文名称、图标、描述和标签">
            <div className="grid grid-cols-[96px_1fr_1fr] gap-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">图标</label>
                <div className="mb-2 flex h-10 w-10 items-center justify-center rounded border border-slate-200 text-sm text-white" style={{ backgroundColor: form.iconColor }}>
                  {form.icon || form.displayName.charAt(0).toUpperCase()}
                </div>
                <div className="grid grid-cols-4 gap-1">
                  {ICONS.map(icon => <button key={icon} onClick={() => setForm(prev => ({ ...prev, icon }))} className="h-6 rounded border border-slate-200 text-xs hover:bg-slate-50">{icon}</button>)}
                </div>
                <div className="mt-2 flex flex-wrap gap-1">
                  {ICON_COLORS.map(color => <button key={color} onClick={() => setForm(prev => ({ ...prev, iconColor: color }))} className="h-5 w-5 rounded border border-slate-200" style={{ backgroundColor: color }} />)}
                </div>
              </div>
              <div className="space-y-3">
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-600">英文名称</label>
                  <input value={form.id} onChange={e => setForm(prev => ({ ...prev, id: e.target.value }))} className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-600">中文名称</label>
                  <input value={form.displayName} onChange={e => setForm(prev => ({ ...prev, displayName: e.target.value }))} className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
                </div>
              </div>
              <div className="space-y-3">
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-600">标签</label>
                  <input value={form.tags} onChange={e => setForm(prev => ({ ...prev, tags: e.target.value }))} placeholder="crm, sales" className="w-full rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-600">描述</label>
                  <textarea value={form.description} onChange={e => setForm(prev => ({ ...prev, description: e.target.value }))} rows={3} className="w-full resize-none rounded border border-slate-300 px-2 py-1.5 text-sm focus:border-blue-400 focus:outline-none" />
                </div>
              </div>
            </div>
          </SectionShell>

          <SectionShell id="properties" title="属性" kicker="本地字段优先；共享属性只在需要复用时引用">
            <div className="mb-2 flex items-center justify-between">
              <div className="text-xs text-slate-400">{fields.length} fields ordered by position</div>
              <div className="flex gap-1">
                <button onClick={addLocalField} className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50">Add field</button>
                <button onClick={addSharedField} disabled={sharedProperties.length === 0} className="rounded border border-blue-200 px-2 py-1 text-xs text-blue-600 hover:bg-blue-50 disabled:opacity-40">Use shared</button>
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
                    <th className="w-44 px-2 py-1">Flags</th>
                    <th className="w-28 px-2 py-1">Ops</th>
                  </tr>
                </thead>
                <tbody>
                  {fields.map((field, index) => {
                    const propertyId = sharedPropertyId(field);
                    const shared = propertyId ? sharedProperties.find(prop => prop.id === propertyId) : undefined;
                    const type = propertyId ? shared?.dataType : field.dataType;
                    return (
                      <tr key={`field-row-${index}`} className="border-t border-slate-100">
                        <td className="px-2 py-1 font-mono text-[11px] text-slate-400">{index + 1}</td>
                        <td className="px-2 py-1">
                          {propertyId ? (
                            <select value={propertyId} onChange={e => updateField(index, { propertyId: e.target.value })} className="w-full rounded border border-slate-300 bg-white px-2 py-1 text-xs">
                              {sharedProperties.map(prop => <option key={prop.id} value={prop.id}>{prop.id}</option>)}
                            </select>
                          ) : (
                            <input value={field.localId ?? ''} placeholder="field_name" onChange={e => updateField(index, { localId: e.target.value })} className="w-full rounded border border-slate-300 px-2 py-1 text-xs" />
                          )}
                        </td>
                        <td className="px-2 py-1"><input disabled={Boolean(propertyId)} value={field.name ?? shared?.name ?? ''} placeholder={propertyId ? '' : 'Display name'} onChange={e => updateField(index, { name: e.target.value })} className="w-full rounded border border-slate-300 px-2 py-1 text-xs disabled:bg-slate-50" /></td>
                        <td className="px-2 py-1">
                          <select disabled={Boolean(propertyId)} value={type ?? 'STRING'} onChange={e => updateField(index, { dataType: e.target.value as DataType })} className="w-full rounded border border-slate-300 bg-white px-1 py-1 text-xs disabled:bg-slate-50">
                            {DATA_TYPES.map(dataType => <option key={dataType} value={dataType}>{dataType}</option>)}
                          </select>
                        </td>
                        <td className="px-2 py-1">
                          <div className="flex flex-wrap gap-2">
                            <label className="flex items-center gap-1"><input type="checkbox" checked={field.overrideRequired ?? false} onChange={e => updateField(index, { overrideRequired: e.target.checked })} />非空</label>
                            <label className="flex items-center gap-1"><input type="checkbox" checked={field.overrideIndex ?? false} onChange={e => updateField(index, { overrideIndex: e.target.checked })} />索引</label>
                            <label className="flex items-center gap-1"><input type="checkbox" disabled={type !== 'STRING'} checked={field.fullTextSearch ?? false} onChange={e => updateField(index, { fullTextSearch: e.target.checked })} />全文</label>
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
                </tbody>
              </table>
            </div>
            <div className="mt-3 grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">主键</label>
                <select value={form.primaryKey} onChange={e => setForm(prev => ({ ...prev, primaryKey: e.target.value }))} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm">
                  <option value="">Select field</option>
                  {fieldOptions.map(option => <option key={option.id} value={option.id}>{option.label}</option>)}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">标题键</label>
                <select value={form.titleKey} onChange={e => setForm(prev => ({ ...prev, titleKey: e.target.value }))} className="w-full rounded border border-slate-300 bg-white px-2 py-1.5 text-sm">
                  <option value="">Select field</option>
                  {fieldOptions.map(option => <option key={option.id} value={option.id}>{option.label}</option>)}
                </select>
              </div>
            </div>
          </SectionShell>

          <SectionShell id="links" title="关联的 LinkType" kicker="查看当前 ObjectType 的入边和出边">
            <div className="grid grid-cols-2 gap-3">
              <div className="rounded border border-slate-200">
                <div className="border-b border-slate-100 bg-slate-50 px-2 py-1 text-xs font-semibold text-slate-600">Outgoing</div>
                {(links?.outgoing ?? []).map(link => <div key={link.id} className="border-t border-slate-100 px-2 py-1 text-xs">{link.name} <span className="text-slate-400">to {link.targetObjectTypeId}</span></div>)}
                {(links?.outgoing ?? []).length === 0 && <div className="px-2 py-4 text-center text-xs text-slate-400">No outgoing links</div>}
              </div>
              <div className="rounded border border-slate-200">
                <div className="border-b border-slate-100 bg-slate-50 px-2 py-1 text-xs font-semibold text-slate-600">Incoming</div>
                {(links?.incoming ?? []).map(link => <div key={link.id} className="border-t border-slate-100 px-2 py-1 text-xs">{link.name} <span className="text-slate-400">from {link.sourceObjectTypeId}</span></div>)}
                {(links?.incoming ?? []).length === 0 && <div className="px-2 py-4 text-center text-xs text-slate-400">No incoming links</div>}
              </div>
            </div>
          </SectionShell>

          <SectionShell id="data" title="数据" kicker="未来用于预览对象实例、样例数据和质量状态">
            <PlaceholderBlock title="Data preview not connected" text="后端当前还没有 ObjectType 数据实例查询接口。这里先保留数据分块，后续接入实例浏览、采样、质量指标和搜索预览。" />
          </SectionShell>

          <SectionShell id="mapping" title="映射数据源" kicker="未来用于配置外部表、API 或事件流到 ObjectType 的映射">
            <PlaceholderBlock title="Mapping source model pending" text="当前模型里还没有数据源映射 DTO/API。这里预留数据源、字段映射、同步策略和血缘影响分析区域。" />
          </SectionShell>

          <SectionShell id="validation" title="校验" kicker="完整度和后端保存错误">
            <div className="grid grid-cols-3 gap-2 text-xs">
              <div className={form.id ? 'rounded border border-green-100 bg-green-50 px-2 py-1 text-green-700' : 'rounded border border-amber-100 bg-amber-50 px-2 py-1 text-amber-700'}>英文名称</div>
              <div className={fields.length > 0 ? 'rounded border border-green-100 bg-green-50 px-2 py-1 text-green-700' : 'rounded border border-amber-100 bg-amber-50 px-2 py-1 text-amber-700'}>属性</div>
              <div className={form.primaryKey ? 'rounded border border-green-100 bg-green-50 px-2 py-1 text-green-700' : 'rounded border border-amber-100 bg-amber-50 px-2 py-1 text-amber-700'}>主键</div>
            </div>
          </SectionShell>
        </main>
      </div>
    </div>
  );
}
