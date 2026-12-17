import { create } from 'zustand';

interface AppState {
  ontologyId: string;
  branchId: string;
  setOntologyId: (ontologyId: string) => void;
  setBranchId: (branchId: string) => void;
}

const savedOntologyId = localStorage.getItem('ontoserv.ontologyId') || 'default';
const savedBranchId = localStorage.getItem('ontoserv.branchId') || 'master';

export const useAppStore = create<AppState>((set, get) => ({
  ontologyId: savedOntologyId,
  branchId: savedBranchId,
  setOntologyId: (ontologyId) => {
    const previousOntologyId = get().ontologyId;
    localStorage.setItem('ontoserv.ontologyId', ontologyId);
    if (previousOntologyId !== ontologyId) {
      localStorage.setItem('ontoserv.branchId', 'master');
      set({ ontologyId, branchId: 'master' });
    } else {
      set({ ontologyId });
    }
  },
  setBranchId: (branchId) => {
    localStorage.setItem('ontoserv.branchId', branchId);
    set({ branchId });
  },
}));

export function getCurrentOntologyId() {
  return useAppStore.getState().ontologyId || 'default';
}

export function getCurrentBranchId() {
  return useAppStore.getState().branchId || 'master';
}
