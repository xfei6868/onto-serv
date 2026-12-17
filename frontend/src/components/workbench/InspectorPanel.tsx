import ActionTypeDetails from '../panels/ActionTypeDetails';
import ActionTypeEditor from '../panels/ActionTypeEditor';
import LinkTypeDetails from '../panels/LinkTypeDetails';
import ObjectTypeDetails from '../panels/ObjectTypeDetails';
import { useCanvasStore } from '../../store/canvas';

export default function InspectorPanel() {
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const selectedNodeType = useCanvasStore(s => s.selectedNodeType);
  const inspectorMode = useCanvasStore(s => s.inspectorMode);

  return (
    <aside className="flex h-full w-[380px] shrink-0 flex-col border-l border-slate-200 bg-white">
      {!selectedNodeType || !selectedNodeId ? (
        <>
          <div className="border-b border-slate-200 px-4 py-3">
            <div className="text-sm font-semibold text-slate-800">Inspector</div>
            <div className="mt-1 text-xs text-slate-400">Select a graph entity or explorer item to inspect it.</div>
          </div>
          <div className="flex flex-1 items-center justify-center px-6 text-center">
            <div>
              <div className="mx-auto mb-3 flex h-10 w-10 items-center justify-center rounded-md border border-slate-200 bg-slate-50 text-sm font-semibold text-slate-400">ID</div>
              <div className="text-sm font-medium text-slate-700">No selection</div>
              <div className="mt-1 text-xs leading-5 text-slate-400">Use the graph canvas or left explorer to inspect ObjectTypes, LinkTypes, and ActionTypes.</div>
            </div>
          </div>
        </>
      ) : (
        <>
          {selectedNodeType === 'OBJECT_TYPE' && (
            <ObjectTypeDetails />
          )}
          {selectedNodeType === 'LINK_TYPE' && (
            <LinkTypeDetails />
          )}
          {selectedNodeType === 'ACTION_TYPE' && (
            inspectorMode === 'edit' ? <ActionTypeEditor /> : <ActionTypeDetails />
          )}
        </>
      )}
    </aside>
  );
}
