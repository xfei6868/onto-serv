import { useMemo } from 'react';
import { useCanvasStore } from '../../store/canvas';
import type { ActionParameter, ActionTypeResponse } from '../../types/ontology';

function targetName(actionType: ActionTypeResponse, objectNames: Map<string, string>, linkNames: Map<string, string>) {
  if (actionType.targetType === 'OBJECT_TYPE') return objectNames.get(actionType.targetId) || actionType.targetId;
  return linkNames.get(actionType.targetId) || actionType.targetId;
}

function formatJson(value: Record<string, unknown> | undefined) {
  if (!value || Object.keys(value).length === 0) return '-';
  return JSON.stringify(value);
}

function parameterDefault(parameter: ActionParameter) {
  if (parameter.defaultValue === undefined) return '-';
  if (typeof parameter.defaultValue === 'string') return parameter.defaultValue;
  return JSON.stringify(parameter.defaultValue);
}

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="rounded border border-slate-200 bg-slate-50 px-2 py-1">
      <div className="text-[10px] uppercase tracking-wide text-slate-400">{label}</div>
      <div className="mt-0.5 truncate text-xs font-semibold text-slate-700">{value}</div>
    </div>
  );
}

export default function ActionTypeDetails() {
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const actionTypes = useCanvasStore(s => s.actionTypes);
  const objectTypes = useCanvasStore(s => s.objectTypes);
  const linkTypes = useCanvasStore(s => s.linkTypes);
  const editNode = useCanvasStore(s => s.editNode);
  const selectNode = useCanvasStore(s => s.selectNode);

  const at = actionTypes.find(item => item.id === selectedNodeId) as ActionTypeResponse | undefined;
  const objectNames = useMemo(() => new Map(objectTypes.map(item => [item.id, item.displayName])), [objectTypes]);
  const linkNames = useMemo(() => new Map(linkTypes.map(item => [item.id, item.name])), [linkTypes]);
  const warnings = useMemo(() => {
    if (!at) return [];
    const targetExists = at.targetType === 'OBJECT_TYPE'
      ? objectTypes.some(item => item.id === at.targetId)
      : linkTypes.some(item => item.id === at.targetId);

    return [
      !targetExists ? 'Target definition missing' : undefined,
      (at.parameters?.length ?? 0) === 0 ? 'No parameters defined' : undefined,
    ].filter(Boolean) as string[];
  }, [at, objectTypes, linkTypes]);

  if (!at || !selectedNodeId) return null;

  const parameters = at.parameters ?? [];
  const requiredRoles = at.requiredRoles ?? [];

  return (
    <div className="flex h-full flex-col bg-white">
      <div className="border-b border-slate-200 px-3 py-2">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <span className="rounded border border-violet-100 bg-violet-50 px-1.5 py-0.5 text-[10px] font-semibold text-violet-700">AT</span>
              <div className="truncate text-sm font-semibold text-slate-800">{at.name}</div>
            </div>
            <div className="truncate font-mono text-[11px] text-slate-400">{at.id}</div>
          </div>
          <div className="flex shrink-0 gap-1">
            <button onClick={() => editNode(at.id, 'ACTION_TYPE')} className="rounded border border-violet-200 px-2 py-1 text-xs text-violet-600 hover:bg-violet-50">Edit</button>
            <button onClick={() => selectNode(null, null)} className="rounded border border-slate-200 px-2 py-1 text-xs text-slate-500 hover:bg-slate-50">Close</button>
          </div>
        </div>
        {at.description && <div className="mt-2 text-xs leading-4 text-slate-500">{at.description}</div>}
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto px-3 py-2">
        <div className="mb-2 grid grid-cols-4 gap-1.5">
          <Stat label="Target" value={at.targetType === 'OBJECT_TYPE' ? 'Object' : 'Link'} />
          <Stat label="Params" value={parameters.length} />
          <Stat label="Roles" value={requiredRoles.length} />
          <Stat label="Logic" value={at.precondition || at.effect ? 'Yes' : 'No'} />
        </div>

        {warnings.length > 0 && (
          <div className="mb-2 rounded border border-amber-200 bg-amber-50 px-2 py-1.5 text-xs text-amber-700">
            {warnings.join(' · ')}
          </div>
        )}

        <section className="rounded border border-slate-200">
          <div className="grid grid-cols-[92px_1fr] border-b border-slate-100 text-xs">
            <div className="bg-slate-50 px-2 py-1 text-[10px] uppercase tracking-wide text-slate-400">Target Type</div>
            <div className="min-w-0 px-2 py-1 font-mono text-[10px] text-slate-600">{at.targetType}</div>
          </div>
          <div className="grid grid-cols-[92px_1fr] text-xs">
            <div className="bg-slate-50 px-2 py-1 text-[10px] uppercase tracking-wide text-slate-400">Target</div>
            <div className="min-w-0 px-2 py-1">
              <div className="truncate font-semibold text-slate-700">{targetName(at, objectNames, linkNames)}</div>
              <div className="truncate font-mono text-[10px] text-slate-400">{at.targetId}</div>
            </div>
          </div>
        </section>

        <section className="mt-3">
          <div className="mb-1 flex items-center justify-between">
            <h4 className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">Parameters</h4>
            <span className="text-[10px] text-slate-400">{parameters.length} params</span>
          </div>
          <div className="overflow-hidden rounded border border-slate-200">
            <table className="w-full table-fixed border-collapse text-left text-xs">
              <thead className="bg-slate-50 text-[10px] uppercase tracking-wide text-slate-400">
                <tr>
                  <th className="w-8 px-2 py-1 font-medium">#</th>
                  <th className="px-2 py-1 font-medium">Name</th>
                  <th className="px-2 py-1 font-medium">Property</th>
                  <th className="w-20 px-2 py-1 font-medium">Default</th>
                </tr>
              </thead>
              <tbody>
                {parameters.length === 0 && (
                  <tr><td colSpan={4} className="px-2 py-4 text-center text-slate-400">No parameters</td></tr>
                )}
                {parameters.map((parameter, index) => (
                  <tr key={`${parameter.name}:${index}`} className="border-t border-slate-100">
                    <td className="px-2 py-1 font-mono text-[11px] text-slate-400">{index + 1}</td>
                    <td className="min-w-0 px-2 py-1">
                      <div className="truncate font-medium text-slate-700">{parameter.name || '-'}</div>
                      <div className="text-[10px] text-slate-400">{parameter.required ? 'required' : 'optional'}</div>
                    </td>
                    <td className="truncate px-2 py-1 font-mono text-[10px] text-slate-500">{parameter.propertyId || '-'}</td>
                    <td className="truncate px-2 py-1 text-[10px] text-slate-500">{parameterDefault(parameter)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        <section className="mt-3">
          <h4 className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Execution Logic</h4>
          <div className="space-y-1.5">
            <div className="rounded border border-slate-200">
              <div className="border-b border-slate-100 bg-slate-50 px-2 py-1 text-[10px] uppercase tracking-wide text-slate-400">Precondition</div>
              <div className="truncate px-2 py-1 font-mono text-[10px] text-slate-500">{formatJson(at.precondition)}</div>
            </div>
            <div className="rounded border border-slate-200">
              <div className="border-b border-slate-100 bg-slate-50 px-2 py-1 text-[10px] uppercase tracking-wide text-slate-400">Effect</div>
              <div className="truncate px-2 py-1 font-mono text-[10px] text-slate-500">{formatJson(at.effect)}</div>
            </div>
          </div>
        </section>

        {requiredRoles.length > 0 && (
          <section className="mt-3">
            <h4 className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-500">Required Roles</h4>
            <div className="flex flex-wrap gap-1">
              {requiredRoles.map(role => (
                <span key={role} className="rounded border border-violet-100 bg-violet-50 px-1.5 py-0.5 text-[10px] text-violet-700">{role}</span>
              ))}
            </div>
          </section>
        )}
      </div>
    </div>
  );
}
