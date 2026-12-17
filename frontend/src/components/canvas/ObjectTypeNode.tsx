import { memo } from 'react';
import { Handle, Position, type NodeProps } from '@xyflow/react';
import { navigate, objectTypeEditPath } from '../../navigation';
import { useAppStore } from '../../store/app';
import type { ObjectTypeResponse } from '../../types/ontology';
import { validateObjectType } from '../../types/ontology';

function ObjectTypeNode({ data, selected }: NodeProps) {
  const ot = data as unknown as ObjectTypeResponse;
  const ontologyId = useAppStore(s => s.ontologyId);
  const branchId = useAppStore(s => s.branchId);
  const validation = validateObjectType(ot);
  const hasWarnings = validation.warnings.length > 0;

  return (
    <div
      className={`
        relative min-w-[160px] max-w-[200px] rounded-lg border-2 bg-white shadow-md
        ${selected ? 'border-blue-500 shadow-blue-200' : 'border-slate-300'}
        ${hasWarnings ? 'border-yellow-400' : ''}
        transition-shadow duration-150
      `}
    >
      <Handle type="target" position={Position.Top} className="!bg-slate-400" />
      <Handle type="source" position={Position.Bottom} className="!bg-slate-400" />

      <div className="flex items-center gap-2 px-3 py-2">
        {/* Icon */}
        <div
          className="flex-shrink-0 w-8 h-8 rounded flex items-center justify-center text-white text-sm"
          style={{ backgroundColor: ot.iconColor ?? '#64748b' }}
        >
          {ot.icon || ot.displayName.charAt(0).toUpperCase()}
        </div>

        {/* Name */}
        <div className="flex-1 min-w-0">
          <div className="text-sm font-medium text-slate-800 truncate">
            {ot.displayName}
          </div>
          <div className="text-xs text-slate-400 truncate">{ot.id}</div>
        </div>

        {/* Warning */}
        {hasWarnings && (
          <div
            className="flex-shrink-0 w-5 h-5 rounded-full bg-yellow-400 flex items-center justify-center text-white text-xs font-bold"
            title={validation.warnings.join(', ')}
          >
            !
          </div>
        )}
      </div>

      {/* Property count badge */}
      {ot.propertyBindings && ot.propertyBindings.length > 0 && (
        <div className="px-3 pb-1.5">
          <span className="text-xs text-slate-400">
            {ot.propertyBindings.length} property{ot.propertyBindings.length !== 1 ? 'ies' : ''}
          </span>
        </div>
      )}

      {selected && (
        <button
          type="button"
          onPointerDown={event => event.stopPropagation()}
          onClick={event => {
            event.stopPropagation();
            navigate(objectTypeEditPath(ontologyId, ot.id, branchId));
          }}
          className="absolute -right-2 -top-2 rounded border border-blue-200 bg-white px-1.5 py-0.5 text-[10px] font-medium text-blue-600 shadow-sm hover:bg-blue-50"
          title={`Edit ${ot.displayName}`}
        >
          Edit
        </button>
      )}
    </div>
  );
}

export default memo(ObjectTypeNode);
