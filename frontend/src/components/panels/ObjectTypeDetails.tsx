import { useMemo } from 'react';
import { navigate, objectTypeEditPath } from '../../navigation';
import { useAppStore } from '../../store/app';
import { useCanvasStore } from '../../store/canvas';
import type { DataType, ObjectTypeResponse, PropertyBinding } from '../../types/ontology';
import { validateObjectType } from '../../types/ontology';

function sortFields(fields: PropertyBinding[]) {
  return [...fields].sort((a, b) => (a.position ?? 0) - (b.position ?? 0));
}

function fieldId(field: PropertyBinding) {
  return field.propertyId || field.localId || '';
}

function fieldName(field: PropertyBinding) {
  return field.name || field.propertyId || field.localId || '';
}

function fieldType(field: PropertyBinding): DataType | string {
  return field.dataType || (field.propertyId ? 'SHARED' : '-');
}

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded border border-slate-200 bg-slate-50 px-2 py-1">
      <div className="text-[10px] uppercase tracking-wide text-slate-400">{label}</div>
      <div className="mt-0.5 truncate text-xs font-semibold text-slate-700">{value}</div>
    </div>
  );
}

export default function ObjectTypeDetails() {
  const ontologyId = useAppStore(s => s.ontologyId);
  const branchId = useAppStore(s => s.branchId);
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const objectTypes = useCanvasStore(s => s.objectTypes);
  const selectNode = useCanvasStore(s => s.selectNode);

  const ot = objectTypes.find(item => item.id === selectedNodeId) as ObjectTypeResponse | undefined;
  const fields = useMemo(() => sortFields(ot?.propertyBindings ?? []), [ot?.propertyBindings]);
  const validation = ot ? validateObjectType(ot) : { warnings: [] };

  if (!ot || !selectedNodeId) return null;

  return (
    <div className="flex h-full flex-col bg-white">
      <div className="border-b border-slate-200 px-3 py-2">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded text-xs font-semibold text-white" style={{ backgroundColor: ot.iconColor ?? '#64748b' }}>
                {ot.icon || ot.displayName.charAt(0).toUpperCase()}
              </div>
              <div className="min-w-0">
                <div className="truncate text-sm font-semibold text-slate-800">{ot.displayName}</div>
                <div className="truncate font-mono text-[11px] text-slate-400">{ot.id}</div>
              </div>
            </div>
          </div>
          <div className="flex shrink-0 gap-1">
            <button onClick={() => navigate(objectTypeEditPath(ontologyId, ot.id, branchId))} className="rounded border border-blue-200 px-2 py-1 text-xs text-blue-600 hover:bg-blue-50">Edit</button>
            <button onClick={() => selectNode(null, null)} className="rounded border border-slate-200 px-2 py-1 text-xs text-slate-500 hover:bg-slate-50">Close</button>
          </div>
        </div>
        {ot.description && <div className="mt-2 text-xs leading-4 text-slate-500">{ot.description}</div>}
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto px-3 py-2">
        <div className="mb-2 grid grid-cols-3 gap-1.5">
          <Stat label="Fields" value={fields.length} />
          <Stat label="Primary" value={ot.primaryKey || '-'} />
          <Stat label="Title" value={ot.titleKey || '-'} />
        </div>

        {validation.warnings.length > 0 && (
          <div className="mb-2 rounded border border-amber-200 bg-amber-50 px-2 py-1.5 text-xs text-amber-700">
            {validation.warnings.join(' · ')}
          </div>
        )}

        <section>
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
                  <th className="w-20 px-2 py-1 font-medium">Flags</th>
                </tr>
              </thead>
              <tbody>
                {fields.length === 0 && (
                  <tr><td colSpan={4} className="px-2 py-4 text-center text-slate-400">No fields</td></tr>
                )}
                {fields.map((field, index) => (
                  <tr key={`${fieldId(field)}:${index}`} className="border-t border-slate-100">
                    <td className="px-2 py-1 font-mono text-[11px] text-slate-400">{index + 1}</td>
                    <td className="min-w-0 px-2 py-1">
                      <div className="truncate font-medium text-slate-700">{fieldName(field)}</div>
                      <div className="truncate font-mono text-[10px] text-slate-400">{fieldId(field)}</div>
                    </td>
                    <td className="px-2 py-1 font-mono text-[10px] text-slate-500">{fieldType(field)}</td>
                    <td className="px-2 py-1 text-[10px] text-slate-500">
                      {field.overrideRequired ? 'required ' : ''}
                      {field.overrideIndex ? 'indexed ' : ''}
                      {field.fullTextSearch ? 'fulltext' : ''}
                      {!field.overrideRequired && !field.overrideIndex && !field.fullTextSearch ? '-' : ''}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        {(ot.implementedInterfaceIds?.length ?? 0) > 0 && (
          <section className="mt-3">
            <h4 className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Interfaces</h4>
            <div className="flex flex-wrap gap-1">
              {ot.implementedInterfaceIds.map(id => (
                <span key={id} className="rounded border border-amber-100 bg-amber-50 px-1.5 py-0.5 text-[10px] text-amber-700">{id}</span>
              ))}
            </div>
          </section>
        )}
      </div>
    </div>
  );
}
