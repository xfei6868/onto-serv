import dagre from 'dagre';
import type { ObjectTypeResponse, LinkTypeResponse } from '../types/ontology';

export interface LayoutOptions {
  direction?: 'TB' | 'LR';
  nodeWidth?: number;
  nodeHeight?: number;
}

export function hierarchicalLayout(
  objectTypes: ObjectTypeResponse[],
  linkTypes: LinkTypeResponse[],
  options: LayoutOptions = {},
): Map<string, { x: number; y: number }> {
  const {
    direction = 'TB',
    nodeWidth = 180,
    nodeHeight = 100,
  } = options;

  const g = new dagre.graphlib.Graph();
  g.setDefaultEdgeLabel(() => ({}));
  g.setGraph({ rankdir: direction, nodesep: 100, ranksep: 140 });

  objectTypes.forEach(ot => {
    g.setNode(ot.id, { width: nodeWidth, height: nodeHeight });
  });

  linkTypes.forEach(lt => {
    g.setEdge(lt.sourceObjectTypeId, lt.targetObjectTypeId);
  });

  dagre.layout(g);

  const positions = new Map<string, { x: number; y: number }>();
  objectTypes.forEach(ot => {
    const node = g.node(ot.id);
    if (node) {
      positions.set(ot.id, {
        x: node.x - nodeWidth / 2,
        y: node.y - nodeHeight / 2,
      });
    }
  });

  return positions;
}
