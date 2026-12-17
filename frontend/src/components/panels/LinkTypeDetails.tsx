import { useMemo } from 'react';
import { navigate, linkTypeEditPath } from '../../navigation';
import { useAppStore } from '../../store/app';
import { useCanvasStore } from '../../store/canvas';
import type { LinkTypeResponse, PropertyBinding } from '../../types/ontology';

function sortFields(fields: PropertyBinding[]) {
  return [...fields].sort((a, b) => (a.position ?? 0) - (b.position ?? 0));
}

function fieldId(field: PropertyBinding) {
  return field.propertyId || field.localId || '';
}

function fieldName(field: PropertyBinding) {
  return field.name || field.propertyId || field.localId || '';
}

function endpointName(id: string, names: Map<string, string>) {
  return names.get(id) || id;
}

function cardinalityLabel(linkType: LinkTypeResponse) {
  if (linkType.cardinality === 'ONE_TO_ONE') return '1:1';
  if (linkType.cardinality === 'ONE_TO_MANY') return '1:N';
  return 'N:M';
}

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded border border-slate-200 bg-slate-50 px-2 py-1">
      <div className="text-[10px] uppercase tracking-wide text-slate-400">{label}</div>
      <div className="mt-0.5 truncate text-xs font-semibold text-slate-700">{value}</div>
    </div>
  );
}

export default function LinkTypeDetails() {
  const ontologyId = useAppStore(s => s.ontologyId);
  const branchId = useAppStore(s => s.branchId);
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const linkTypes = useCanvasStore(s => s.linkTypes);
  const objectTypes = useCanvasStore(s => s.objectTypes);
  const selectNode = useCanvasStore(s => s.selectNode);

  const lt = linkTypes.find(item => item.id === selectedNodeId) as LinkTypeResponse | undefined;
  const names = useMemo(() => new Map(objectTypes.map(item => [item.id, item.displayName])), [objectTypes]);
  const fields = useMemo(() => sortFields(lt?.propertyBindings ?? []), [lt?.propertyBindings]);
  const warnings = useMemo(() => {
    if (!lt) return [];
    return [
      !lt.reverseName ? 'Reverse name missing' : undefined,
      !lt.sourceObjectTypeId ? 'Source ObjectType missing' : undefined,
      !lt.targetObjectTypeId ? 'Target ObjectType missing' : undefined,
    ].filter(Boolean) as string[];
  }, [lt]);

  if (!lt || !selectedNodeId) return null;

  return (
    <div className="flex h-full flex-col bg-white">
      <div className="border-b border-slate-200 px-3 py-2">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <span className="rounded border border-emerald-100 bg-emerald-50 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-700">LT</span>
              <div className="truncate text-sm font-semibold text-slate-800">{lt.name}</div>
            </div>
            <div className="truncate font-mono text-[11px] text-slate-400">{lt.id}</div>
          </div>
          <div className="flex shrink-0 gap-1">
            <button onClick={() => navigate(linkTypeEditPath(ontologyId, lt.id, branchId))} className="rounded border border-emerald-200 px-2 py-1 text-xs text-emerald-600 hover:bg-emerald-50">Edit</button>
            <button onClick={() => selectNode(null, null)} className="rounded border border-slate-200 px-2 py-1 text-xs text-slate-500 hover:bg-slate-50">Close</button>
          </div>
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto px-3 py-2">
        <div className="mb-2 grid grid-cols-4 gap-1.5">
          <Stat label="Fields" value={fields.length} />
          <Stat label="Cardinality" value={cardinalityLabel(lt)} />
          <Stat label="Direction" value={lt.bidirectional ? 'Both' : 'Forward'} />
          <Stat label="Semantic" value={lt.semantic} />
        </div>

        {warnings.length > 0 && (
          <div className="mb-2 rounded border border-amber-200 bg-amber-50 px-2 py-1.5 text-xs text-amber-700">
            {warnings.join(' · ')}
          </div>
        )}

        <section className="rounded border border-slate-200">
          <div className="grid grid-cols-[1fr_56px_1fr] items-center gap-2 px-2 py-2">
            <div className="min-w-0">
              <div className="text-[10px] uppercase tracking-wide text-slate-400">Source</div>
              <div className="truncate text-xs font-semibold text-slate-700">{endpointName(lt.sourceObjectTypeId, names)}</div>
              <div className="truncate font-mono text-[10px] text-slate-400">{lt.sourceObjectTypeId}</div>
            </div>
            <div className="rounded border border-emerald-100 bg-emerald-50 px-1 py-0.5 text-center text-[10px] font-semibold text-emerald-700">
              {cardinalityLabel(lt)}
            </div>
            <div className="min-w-0 text-right">
              <div className="text-[10px] uppercase tracking-wide text-slate-400">Target</div>
              <div className="truncate text-xs font-semibold text-slate-700">{endpointName(lt.targetObjectTypeId, names)}</div>
              <div className="truncate font-mono text-[10px] text-slate-400">{lt.targetObjectTypeId}</div>
            </div>
          </div>
          <div className="grid grid-cols-3 border-t border-slate-100 text-xs">
            <div className="px-2 py-1">
              <div className="text-[10px] text-slate-400">Reverse</div>
              <div className="truncate text-slate-700">{lt.reverseName || '-'}</div>
            </div>
            <div className="border-l border-slate-100 px-2 py-1">
              <div className="text-[10px] text-slate-400">Direction</div>
              <div className="truncate text-slate-700">{lt.bidirectional ? 'Bidirectional' : 'Forward'}</div>
            </div>
            <div className="border-l border-slate-100 px-2 py-1">
              <div className="text-[10px] text-slate-400">Semantic</div>
              <div className="truncate text-slate-700">{lt.semantic}</div>
            </div>
          </div>
        </section>

        <section className="mt-3">
          <div className="mb-1 flex items-center justify-between">
            <h4 className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">Fields</h4>
            <span className="text-[10px] text-slate-400">ordered by position</span>
          </div>
          <div className="overflow-hidden rounded border border-slate-200">
            <table className="w-full table-fixed border-collapse text-left text-xs">
              <thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-400">
                <tr>
                  <th className="w-8 px-2 py-1 font-medium">#</th>
                  <th className="px-2 py-1 font-medium">Field</th>
                  <th className="w-16 px-2 py-1 font-medium">Type</th>
                  <th className="w-24 px-2 py-1 font-medium">Flags</th>
                </tr>
              </thead>
              <tbody>
                {fields.length === 0 && (
                  <tr><td colSpan={4} className="px-2 py-4 text-center text-slate-400">No link fields</td></tr>
                )}
                {fields.map((field, index) => (
                  <tr key={`${fieldId(field)}:${index}`} className="border-t border-slate-100">
                    <td className="px-2 py-1 font-mono text-[11px] text-slate-400">{index + 1}</td>
                    <td className="min-w-0 px-2 py-1">
                      <div className="truncate font-medium text-slate-700">{fieldName(field)}</div>
                      <div className="truncate font-mono text-[10px] text-slate-400">{fieldId(field)}</div>
                    </td>
                    <td className="px-2 py-1 font-mono text-[10px] text-slate-500">{field.dataType || (field.propertyId ? 'SHARED' : '-')}</td>
                    <td className="px-2 py-1 text-[10px] text-slate-500">
                      {field.overrideRequired ? 'required ' : ''}
                      {field.overrideIndex ? 'indexed' : ''}
                      {field.overrideDefault !== undefined ? ' default' : ''}
                      {!field.overrideRequired && !field.overrideIndex && field.overrideDefault === undefined ? '-' : ''}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      </div>
    </div>
  );
}
