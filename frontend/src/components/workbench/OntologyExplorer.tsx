import { useMemo, useState } from 'react';
import { navigate, linkTypeEditPath, objectTypeEditPath } from '../../navigation';
import { useAppStore } from '../../store/app';
import { useCanvasStore } from '../../store/canvas';
import { validateObjectType } from '../../types/ontology';

type EntityType = 'OBJECT_TYPE' | 'LINK_TYPE' | 'ACTION_TYPE';

interface ExplorerRow {
  id: string;
  name: string;
  type: EntityType;
  meta: string;
  warning?: string;
}

const TYPE_META: Record<EntityType, { label: string; short: string; color: string }> = {
  OBJECT_TYPE: { label: 'ObjectTypes', short: 'OT', color: 'text-blue-600 bg-blue-50 border-blue-100' },
  LINK_TYPE: { label: 'LinkTypes', short: 'LT', color: 'text-emerald-600 bg-emerald-50 border-emerald-100' },
  ACTION_TYPE: { label: 'ActionTypes', short: 'AT', color: 'text-violet-600 bg-violet-50 border-violet-100' },
};

function Section({
  type,
  rows,
  selectedId,
  selectedType,
  onSelect,
  onEdit,
}: {
  type: EntityType;
  rows: ExplorerRow[];
  selectedId: string | null;
  selectedType: EntityType | null;
  onSelect: (id: string, type: EntityType) => void;
  onEdit: (id: string, type: EntityType) => void;
}) {
  const [open, setOpen] = useState(true);
  const meta = TYPE_META[type];

  return (
    <section className="border-b border-slate-200">
      <button
        type="button"
        onClick={() => setOpen(!open)}
        className="flex h-9 w-full items-center justify-between px-3 text-left"
      >
        <span className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">{meta.label}</span>
        <span className="rounded border border-slate-200 bg-slate-50 px-1.5 py-0.5 text-[10px] text-slate-500">{rows.length}</span>
      </button>
      {open && (
        <div className="space-y-0.5 px-2 pb-2">
          {rows.length === 0 && <div className="px-2 py-2 text-xs text-slate-400">No definitions</div>}
          {rows.map(row => {
            const isSelected = selectedId === row.id && selectedType === row.type;

            return (
              <div
                key={`${row.type}:${row.id}`}
                className={`group grid w-full grid-cols-[1fr_auto] items-center gap-2 rounded-md px-2 py-1.5 text-left ${
                  isSelected ? 'bg-slate-900 text-white' : 'text-slate-700 hover:bg-slate-100'
                }`}
              >
                <button
                  type="button"
                  onClick={() => onSelect(row.id, row.type)}
                  className="grid min-w-0 grid-cols-[28px_1fr_auto] items-center gap-2 text-left"
                  title={`Inspect ${row.name}`}
                >
                  <span className={`rounded border px-1 py-0.5 text-[10px] font-semibold ${isSelected ? 'border-white/20 bg-white/10 text-white' : meta.color}`}>
                    {meta.short}
                  </span>
                  <span className="min-w-0">
                    <span className="block truncate text-xs font-medium">{row.name}</span>
                    <span className={`block truncate text-[10px] ${isSelected ? 'text-slate-300' : 'text-slate-400'}`}>{row.meta}</span>
                  </span>
                  {row.warning ? (
                    <span title={row.warning} className={`text-xs ${isSelected ? 'text-amber-200' : 'text-amber-500'}`}>!</span>
                  ) : (
                    <span />
                  )}
                </button>
                <button
                  type="button"
                  onClick={(event) => {
                    event.stopPropagation();
                    onEdit(row.id, row.type);
                  }}
                  className={`rounded border px-1.5 py-0.5 text-[10px] ${
                    isSelected
                      ? 'border-white/20 bg-white/10 text-white hover:bg-white/20'
                      : 'border-slate-200 text-slate-400 opacity-0 hover:bg-white hover:text-slate-700 group-hover:opacity-100'
                  }`}
                  title={`Edit ${row.name}`}
                >
                  Edit
                </button>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}

export default function OntologyExplorer() {
  const ontologyId = useAppStore(s => s.ontologyId);
  const branchId = useAppStore(s => s.branchId);
  const objectTypes = useCanvasStore(s => s.objectTypes);
  const linkTypes = useCanvasStore(s => s.linkTypes);
  const actionTypes = useCanvasStore(s => s.actionTypes);
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const selectedNodeType = useCanvasStore(s => s.selectedNodeType);
  const selectNode = useCanvasStore(s => s.selectNode);
  const editNode = useCanvasStore(s => s.editNode);

  const handleEdit = (id: string, type: EntityType) => {
    if (type === 'OBJECT_TYPE') {
      navigate(objectTypeEditPath(ontologyId, id, branchId));
      return;
    }
    if (type === 'LINK_TYPE') {
      navigate(linkTypeEditPath(ontologyId, id, branchId));
      return;
    }
    editNode(id, type);
  };

  const rows = useMemo(() => {
    const objects: ExplorerRow[] = objectTypes.map(ot => {
      const validation = validateObjectType(ot);
      return {
        id: ot.id,
        name: ot.displayName,
        type: 'OBJECT_TYPE',
        meta: `${ot.propertyBindings?.length ?? 0} fields`,
        warning: validation.warnings[0],
      };
    });

    const links: ExplorerRow[] = linkTypes.map(lt => ({
      id: lt.id,
      name: lt.name,
      type: 'LINK_TYPE',
      meta: `${lt.sourceObjectTypeId} -> ${lt.targetObjectTypeId}`,
      warning: !lt.reverseName ? 'Reverse name missing' : undefined,
    }));

    const actions: ExplorerRow[] = actionTypes.map(at => ({
      id: at.id,
      name: at.name,
      type: 'ACTION_TYPE',
      meta: `${at.targetType} · ${at.targetId}`,
      warning: (at.parameters?.length ?? 0) === 0 ? 'No parameters defined' : undefined,
    }));

    return { objects, links, actions };
  }, [objectTypes, linkTypes, actionTypes]);

  return (
    <aside className="flex h-full w-72 shrink-0 flex-col border-r border-slate-200 bg-white">
      <div className="border-b border-slate-200 px-3 py-3">
        <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">Explorer</div>
        <div className="mt-1 text-[11px] text-slate-400">Ontology definitions and graph selection</div>
      </div>
      <div className="min-h-0 flex-1 overflow-y-auto">
        <Section type="OBJECT_TYPE" rows={rows.objects} selectedId={selectedNodeId} selectedType={selectedNodeType} onSelect={selectNode} onEdit={handleEdit} />
        <Section type="LINK_TYPE" rows={rows.links} selectedId={selectedNodeId} selectedType={selectedNodeType} onSelect={selectNode} onEdit={handleEdit} />
        <Section type="ACTION_TYPE" rows={rows.actions} selectedId={selectedNodeId} selectedType={selectedNodeType} onSelect={selectNode} onEdit={handleEdit} />
      </div>
    </aside>
  );
}
