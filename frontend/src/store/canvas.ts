import { create } from 'zustand';
import type { ObjectTypeResponse, LinkTypeResponse, ActionTypeResponse } from '../types/ontology';

interface CanvasState {
  // Graph data
  objectTypes: ObjectTypeResponse[];
  linkTypes: LinkTypeResponse[];
  actionTypes: ActionTypeResponse[];

  // Selection
  selectedNodeId: string | null;
  selectedNodeType: 'OBJECT_TYPE' | 'LINK_TYPE' | 'ACTION_TYPE' | null;
  inspectorMode: 'view' | 'edit';

  // Viewport
  viewport: { x: number; y: number; zoom: number };

  // Filters
  tagsFilter: string;

  // Loading state
  loading: boolean;
  error: string | null;

  // Actions
  setGraphData: (objectTypes: ObjectTypeResponse[], linkTypes: LinkTypeResponse[], actionTypes: ActionTypeResponse[]) => void;
  selectNode: (id: string | null, type?: 'OBJECT_TYPE' | 'LINK_TYPE' | 'ACTION_TYPE' | null) => void;
  editNode: (id: string, type: 'OBJECT_TYPE' | 'LINK_TYPE' | 'ACTION_TYPE') => void;
  setInspectorMode: (mode: 'view' | 'edit') => void;
  setViewport: (viewport: { x: number; y: number; zoom: number }) => void;
  setFilters: (namespace: string, tags: string) => void;
  setLoading: (loading: boolean) => void;
  setError: (error: string | null) => void;

  // Derived helpers
  getSelectedObjectType: () => ObjectTypeResponse | undefined;
  getSelectedLinkType: () => LinkTypeResponse | undefined;
  getSelectedActionType: () => ActionTypeResponse | undefined;
  getFilteredObjectTypes: () => ObjectTypeResponse[];
}

export const useCanvasStore = create<CanvasState>((set, get) => ({
  objectTypes: [],
  linkTypes: [],
  actionTypes: [],

  selectedNodeId: null,
  selectedNodeType: null,
  inspectorMode: 'view',

  viewport: { x: 0, y: 0, zoom: 1 },

  tagsFilter: '',

  loading: false,
  error: null,

  setGraphData: (objectTypes, linkTypes, actionTypes) =>
    set({ objectTypes, linkTypes, actionTypes }),

  selectNode: (id, type = null) =>
    set({ selectedNodeId: id, selectedNodeType: type, inspectorMode: 'view' }),

  editNode: (id, type) =>
    set({ selectedNodeId: id, selectedNodeType: type, inspectorMode: 'edit' }),

  setInspectorMode: (mode) =>
    set({ inspectorMode: mode }),

  setViewport: (viewport) =>
    set({ viewport }),

  setFilters: (_namespace, tags) =>
    set({ tagsFilter: tags }),

  setLoading: (loading) => set({ loading }),

  setError: (error) => set({ error }),

  getSelectedObjectType: () => {
    const { selectedNodeId, objectTypes } = get();
    if (!selectedNodeId) return undefined;
    return objectTypes.find(ot => ot.id === selectedNodeId);
  },

  getSelectedLinkType: () => {
    const { selectedNodeId, linkTypes } = get();
    if (!selectedNodeId) return undefined;
    return linkTypes.find(lt => lt.id === selectedNodeId);
  },

  getSelectedActionType: () => {
    const { selectedNodeId, actionTypes } = get();
    if (!selectedNodeId) return undefined;
    return actionTypes.find(at => at.id === selectedNodeId);
  },

  getFilteredObjectTypes: () => {
    const { objectTypes, tagsFilter } = get();
    return objectTypes.filter(ot => {
      if (tagsFilter && (!ot.tags || !ot.tags.some(t => t.includes(tagsFilter)))) return false;
      return true;
    });
  },
}));
