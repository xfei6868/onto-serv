import { useAppStore } from '../../store/app';
import { useCanvasStore } from '../../store/canvas';
import { validateObjectType } from '../../types/ontology';

export default function WorkbenchStatusBar() {
  const ontologyId = useAppStore(s => s.ontologyId);
  const branchId = useAppStore(s => s.branchId);
  const objectTypes = useCanvasStore(s => s.objectTypes);
  const linkTypes = useCanvasStore(s => s.linkTypes);
  const actionTypes = useCanvasStore(s => s.actionTypes);
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const selectedNodeType = useCanvasStore(s => s.selectedNodeType);
  const loading = useCanvasStore(s => s.loading);
  const error = useCanvasStore(s => s.error);

  const warnings =
    objectTypes.filter(ot => !validateObjectType(ot).valid).length +
    linkTypes.filter(lt => !lt.reverseName).length +
    actionTypes.filter(at => (at.parameters?.length ?? 0) === 0).length;

  return (
    <footer className="flex h-8 shrink-0 items-center justify-between border-t border-slate-200 bg-slate-50 px-3 text-[11px] text-slate-500">
      <div className="flex items-center gap-4">
        <span className="font-mono">ontology:{ontologyId}</span>
        <span className="font-mono">branch:{branchId}</span>
        <span>{objectTypes.length} objects</span>
        <span>{linkTypes.length} links</span>
        <span>{actionTypes.length} actions</span>
        <span className={warnings > 0 ? 'text-amber-600' : 'text-emerald-600'}>{warnings} warnings</span>
      </div>
      <div className="flex min-w-0 items-center gap-4">
        {error && <span className="max-w-[360px] truncate text-red-500">{error}</span>}
        {loading && <span className="text-blue-500">Loading graph...</span>}
        {selectedNodeId ? <span className="font-mono">{selectedNodeType}:{selectedNodeId}</span> : <span>No selection</span>}
      </div>
    </footer>
  );
}
