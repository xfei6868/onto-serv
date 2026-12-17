import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  ReactFlow,
  Background,
  Controls,
  MiniMap,
  type Node,
  type Edge,
  type Connection,
  useReactFlow,
  BackgroundVariant,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';

import { ontology, linkTypes as ltApi } from '../../api/client';
import { linkTypeEditPath, navigate, objectTypeEditPath } from '../../navigation';
import { useCanvasStore } from '../../store/canvas';
import { useAppStore } from '../../store/app';
import type {
  ObjectTypeResponse, LinkTypeResponse, ActionTypeResponse,
  Cardinality, Semantic,
} from '../../types/ontology';
import { hierarchicalLayout } from '../../engine/layout';
import ObjectTypeNode from './ObjectTypeNode';

const nodeTypes = {
  objectType: ObjectTypeNode,
};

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

function toReactFlowNodes(
  objectTypes: ObjectTypeResponse[],
  actionTypes: ActionTypeResponse[],
  positions: Map<string, { x: number; y: number }>,
  selectedId: string | null,
): Node[] {
  const nodes: Node[] = [];

  objectTypes.forEach(ot => {
    const pos = positions.get(ot.id) ?? { x: 0, y: 0 };
    nodes.push({
      id: ot.id,
      type: 'objectType',
      position: pos,
      selected: selectedId === ot.id,
      data: ot as unknown as Record<string, unknown>,
    });
  });

  actionTypes.forEach((at, i) => {
    const targetPos = positions.get(at.targetId);
    const offsetX = 200 + (i % 3) * 60;
    const offsetY = (i % 3) * 40;
    nodes.push({
      id: at.id,
      type: 'actionType',
      selected: selectedId === at.id,
      position: {
        x: (targetPos?.x ?? 0) + offsetX,
        y: (targetPos?.y ?? 0) + offsetY,
      },
      data: {
        label: (
          <div className="text-[10px] border border-dashed border-slate-300 rounded px-1 py-0.5 bg-slate-50">
            {at.name}
          </div>
        ),
      },
      style: {
        background: 'transparent',
        border: selectedId === at.id ? '1px solid #7c3aed' : 'none',
        fontSize: '10px',
      },
    });
  });

  return nodes;
}

function toReactFlowEdges(linkTypes: LinkTypeResponse[], selectedId: string | null): Edge[] {
  return linkTypes.map(lt => ({
    id: lt.id,
    source: lt.sourceObjectTypeId,
    target: lt.targetObjectTypeId,
    label: lt.name,
    type: 'smoothstep',
    animated: false,
    style: { stroke: selectedId === lt.id ? '#059669' : '#94a3b8', strokeWidth: selectedId === lt.id ? 3 : 2 },
    labelStyle: { fontSize: 11, fill: selectedId === lt.id ? '#047857' : '#64748b' },
    labelBgStyle: { fill: '#fff' },
    markerEnd: { type: 'arrowclosed' as const, color: selectedId === lt.id ? '#059669' : '#94a3b8' },
  }));
}

export default function GraphCanvas() {
  const ontologyId = useAppStore(s => s.ontologyId);
  const branchId = useAppStore(s => s.branchId);
  const { fitView } = useReactFlow();
  const setGraphData = useCanvasStore(s => s.setGraphData);
  const selectNode = useCanvasStore(s => s.selectNode);
  const selectedNodeId = useCanvasStore(s => s.selectedNodeId);
  const selectedNodeType = useCanvasStore(s => s.selectedNodeType);
  const tagsFilter = useCanvasStore(s => s.tagsFilter);
  const setLoading = useCanvasStore(s => s.setLoading);
  const setError = useCanvasStore(s => s.setError);
  const loading = useCanvasStore(s => s.loading);
  const editNode = useCanvasStore(s => s.editNode);

  // Graph data
  const objectTypes = useCanvasStore(s => s.objectTypes);
  const linkTypes = useCanvasStore(s => s.linkTypes);
  const actionTypes = useCanvasStore(s => s.actionTypes);

  // Layout mode
  const [useGridLayout, setUseGridLayout] = useState(true);

  // Connect modal state
  const [connectSource, setConnectSource] = useState<string | null>(null);
  const [connectTarget, setConnectTarget] = useState<string | null>(null);
  const [connectId, setConnectId] = useState('');
  const [connectName, setConnectName] = useState('');
  const [connectCardinality, setConnectCardinality] = useState<Cardinality>('ONE_TO_MANY');
  const [connectReverseName, setConnectReverseName] = useState('');
  const [connectBidirectional, setConnectBidirectional] = useState(true);
  const [connectSemantic, setConnectSemantic] = useState<Semantic>('NONE');
  const [connecting, setConnecting] = useState(false);

  const loadGraph = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ontology.graph({
        tags: tagsFilter || undefined,
      });
      setGraphData(data.objectTypes, data.linkTypes, data.actionTypes);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load graph');
    } finally {
      setLoading(false);
    }
  }, [ontologyId, branchId, tagsFilter, setGraphData, setLoading, setError]);

  useEffect(() => {
    loadGraph();
  }, [loadGraph]);

  const positions = useMemo(() => {
    if (useGridLayout) {
      // Simple grid layout
      const cols = Math.ceil(Math.sqrt(objectTypes.length));
      const H_SPACING = 240;
      const V_SPACING = 160;
      const startX = 100;
      const startY = 100;
      const map = new Map<string, { x: number; y: number }>();
      objectTypes.forEach((ot, i) => {
        map.set(ot.id, {
          x: startX + (i % cols) * H_SPACING,
          y: startY + Math.floor(i / cols) * V_SPACING,
        });
      });
      return map;
    }
    return hierarchicalLayout(objectTypes, linkTypes);
  }, [objectTypes, linkTypes, useGridLayout]);

  const nodes = useMemo(
    () => toReactFlowNodes(objectTypes, actionTypes, positions, selectedNodeId),
    [objectTypes, actionTypes, positions, selectedNodeId],
  );

  const edges = useMemo(
    () => toReactFlowEdges(linkTypes, selectedNodeId),
    [linkTypes, selectedNodeId],
  );

  const onNodeClick = useCallback(
    (_event: React.MouseEvent, node: Node) => {
      const type = node.type === 'objectType' ? 'OBJECT_TYPE' as const : 'ACTION_TYPE' as const;
      selectNode(node.id, type);
    },
    [selectNode],
  );

  const onEdgeClick = useCallback(
    (_event: React.MouseEvent, edge: Edge) => {
      selectNode(edge.id, 'LINK_TYPE');
    },
    [selectNode],
  );

  const onPaneClick = useCallback(() => {
    selectNode(null, null);
  }, [selectNode]);

  const onConnect = useCallback(
    (connection: Connection) => {
      if (!connection.source || !connection.target) return;
      if (connection.source === connection.target) {
        alert('Source and target cannot be the same ObjectType.');
        return;
      }
      setConnectSource(connection.source);
      setConnectTarget(connection.target);
      setConnectId('');
      setConnectName('');
      setConnectCardinality('ONE_TO_MANY');
      setConnectReverseName('');
      setConnectBidirectional(true);
      setConnectSemantic('NONE');
    },
    [],
  );

  const handleCreateLink = async () => {
    if (!connectSource || !connectTarget || !connectId.trim() || !connectName.trim()) return;
    setConnecting(true);
    try {
      const created = await ltApi.create({
        id: connectId.trim(),
        name: connectName.trim(),
        sourceObjectTypeId: connectSource,
        targetObjectTypeId: connectTarget,
        cardinality: connectCardinality,
        reverseName: connectReverseName || undefined,
        bidirectional: connectBidirectional,
        semantic: connectSemantic,
      });
      setGraphData(objectTypes, [...linkTypes, created], actionTypes);
      selectNode(created.id, 'LINK_TYPE');
      closeConnectModal();
    } catch (err) {
      alert(err instanceof Error ? err.message : 'Create failed');
    } finally {
      setConnecting(false);
    }
  };

  const closeConnectModal = () => {
    setConnectSource(null);
    setConnectTarget(null);
  };

  const toggleLayout = () => {
    setUseGridLayout(!useGridLayout);
  };

  const openFullEditor = () => {
    if (!selectedNodeId || !selectedNodeType) return;
    if (selectedNodeType === 'OBJECT_TYPE') {
      navigate(objectTypeEditPath(ontologyId, selectedNodeId, branchId));
      return;
    }
    if (selectedNodeType === 'LINK_TYPE') {
      navigate(linkTypeEditPath(ontologyId, selectedNodeId, branchId));
      return;
    }
    editNode(selectedNodeId, selectedNodeType);
  };

  // Fit view when data first loads
  useEffect(() => {
    if (nodes.length > 0 && !loading) {
      const timer = setTimeout(() => fitView({ padding: 0.2, duration: 300 }), 100);
      return () => clearTimeout(timer);
    }
  }, [nodes.length, loading, fitView]);

  if (loading && nodes.length === 0) {
    return (
      <div className="flex h-full items-center justify-center text-slate-400">
        <div className="flex flex-col items-center gap-2">
          <div className="w-8 h-8 border-2 border-slate-300 border-t-blue-500 rounded-full animate-spin" />
          <span className="text-sm">Loading ontology...</span>
        </div>
      </div>
    );
  }

  return (
    <div className="relative h-full w-full bg-slate-100">
      <ReactFlow
        nodes={nodes}
        edges={edges}
        nodeTypes={nodeTypes}
        onNodeClick={onNodeClick}
        onEdgeClick={onEdgeClick}
        onConnect={onConnect}
        onPaneClick={onPaneClick}
        fitView
        minZoom={0.1}
        maxZoom={2}
        snapToGrid
        snapGrid={[16, 16]}
        deleteKeyCode={null}
        connectionLineStyle={{ stroke: '#3b82f6', strokeWidth: 2 }}
      >
        <Background variant={BackgroundVariant.Dots} gap={24} size={1} color="#dbe3ee" />
        <Controls className="!border !border-slate-200 !rounded-lg !shadow-sm" />
        <MiniMap
          className="!border !border-slate-200 !rounded-lg !shadow-sm"
          nodeColor={(node) => {
            if (node.type === 'objectType') return '#3b82f6';
            return '#94a3b8';
          }}
        />
      </ReactFlow>

      <div className="absolute right-3 top-3 z-10 flex items-center gap-2 rounded-md border border-slate-200 bg-white/95 px-2 py-1 shadow-sm">
        <span className="text-[11px] font-medium text-slate-500">Graph</span>
        <button
          onClick={toggleLayout}
          className="rounded border border-slate-200 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50"
        >
          {useGridLayout ? 'Auto Layout' : 'Grid Layout'}
        </button>
      </div>

      {selectedNodeId && (
        <div className="absolute bottom-3 left-3 z-10 flex items-center gap-2 rounded-md border border-slate-200 bg-white/90 px-2 py-1 text-xs text-slate-500 shadow-sm">
          <span>selected: {selectedNodeId}</span>
          {selectedNodeType && (
            <button
              type="button"
              onClick={openFullEditor}
              className="rounded border border-slate-200 px-1.5 py-0.5 text-[10px] text-slate-600 hover:bg-slate-50"
            >
              Edit
            </button>
          )}
        </div>
      )}

      {!loading && nodes.length === 0 && (
        <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
          <div className="rounded-md border border-slate-200 bg-white/95 px-5 py-4 text-center shadow-sm">
            <div className="text-sm font-medium text-slate-700">No graph definitions</div>
            <div className="mt-1 text-xs text-slate-400">Create an ObjectType from the workspace bar.</div>
          </div>
        </div>
      )}

      {/* Connect modal: create LinkType after dragging between nodes */}
      {connectSource && connectTarget && (
        <div className="fixed inset-0 bg-black/30 flex items-center justify-center z-50">
          <div className="bg-white rounded-xl shadow-xl p-6 w-96 max-h-[90vh] overflow-y-auto">
            <h3 className="text-lg font-semibold text-slate-800 mb-1">Create LinkType</h3>
            <p className="text-xs text-slate-400 mb-4">
              {connectSource} → {connectTarget}
            </p>
            <div className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">
                  ID <span className="text-red-400">*</span>
                </label>
                <input
                  type="text"
                  value={connectId}
                  onChange={e => setConnectId(e.target.value)}
                  placeholder="e.g. user_has_account"
                  className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
                  autoFocus
                  onKeyDown={e => e.key === 'Enter' && handleCreateLink()}
                />
                <p className="text-[10px] text-slate-400 mt-0.5">Lowercase, start with letter. Max 255 chars.</p>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">
                  Name <span className="text-red-400">*</span>
                </label>
                <input
                  type="text"
                  value={connectName}
                  onChange={e => setConnectName(e.target.value)}
                  placeholder="e.g. Has Account"
                  className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
                  onKeyDown={e => e.key === 'Enter' && handleCreateLink()}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">Cardinality</label>
                <select
                  value={connectCardinality}
                  onChange={e => setConnectCardinality(e.target.value as Cardinality)}
                  className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400 bg-white"
                >
                  {CARDINALITY_OPTIONS.map(opt => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">Reverse Name</label>
                <input
                  type="text"
                  value={connectReverseName}
                  onChange={e => setConnectReverseName(e.target.value)}
                  placeholder="e.g. Belongs To User"
                  className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400"
                />
              </div>
              <div className="flex items-center gap-2">
                <input
                  type="checkbox"
                  id="connect-bidirectional"
                  checked={connectBidirectional}
                  onChange={e => setConnectBidirectional(e.target.checked)}
                  className="w-3.5 h-3.5"
                />
                <label htmlFor="connect-bidirectional" className="text-xs font-medium text-slate-600">Bidirectional</label>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">Semantic</label>
                <select
                  value={connectSemantic}
                  onChange={e => setConnectSemantic(e.target.value as Semantic)}
                  className="w-full border border-slate-300 rounded px-2 py-1.5 text-sm focus:outline-none focus:border-blue-400 bg-white"
                >
                  {SEMANTIC_OPTIONS.map(opt => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              </div>
            </div>
            <div className="flex justify-end gap-2 mt-4">
              <button
                onClick={closeConnectModal}
                className="px-4 py-1.5 text-sm text-slate-600 hover:bg-slate-100 rounded"
              >
                Cancel
              </button>
              <button
                onClick={handleCreateLink}
                disabled={connecting || !connectId.trim() || !connectName.trim()}
                className="px-4 py-1.5 text-sm bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50"
              >
                {connecting ? 'Creating...' : 'Create'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
