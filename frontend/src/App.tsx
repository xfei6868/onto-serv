import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ReactFlowProvider } from '@xyflow/react';
import { useEffect, useState } from 'react';

import Toolbar from './components/toolbar/Toolbar';
import GraphCanvas from './components/canvas/GraphCanvas';
import OntologyExplorer from './components/workbench/OntologyExplorer';
import InspectorPanel from './components/workbench/InspectorPanel';
import WorkbenchStatusBar from './components/workbench/WorkbenchStatusBar';
import OntologyHome from './components/home/OntologyHome';
import LinkTypeFullEditor from './components/editors/LinkTypeFullEditor';
import ObjectTypeFullEditor from './components/editors/ObjectTypeFullEditor';
import { navigate, ontologyPath } from './navigation';
import { useAppStore } from './store/app';
import type { OntologyResponse } from './types/ontology';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
    },
  },
});

function WorkbenchLayout({ onHome }: { onHome: () => void }) {
  return (
    <div className="flex h-screen w-screen flex-col bg-slate-100 text-slate-900">
      <Toolbar onHome={onHome} />
      <div className="flex min-h-0 flex-1 overflow-hidden">
        <OntologyExplorer />
        <main className="min-w-0 flex-1 bg-slate-100">
          <ReactFlowProvider>
            <GraphCanvas />
          </ReactFlowProvider>
        </main>
        <InspectorPanel />
      </div>
      <WorkbenchStatusBar />
    </div>
  );
}

type Route =
  | { name: 'home' }
  | { name: 'workbench'; ontologyId: string }
  | { name: 'objectTypeEdit'; ontologyId: string; objectTypeId: string }
  | { name: 'linkTypeEdit'; ontologyId: string; linkTypeId: string };

function parseRoute(): Route {
  const objectTypeEdit = window.location.pathname.match(/^\/ontologies\/([^/]+)\/object-types\/([^/]+)\/edit\/?$/);
  if (objectTypeEdit?.[1] && objectTypeEdit?.[2]) {
    return {
      name: 'objectTypeEdit',
      ontologyId: decodeURIComponent(objectTypeEdit[1]),
      objectTypeId: decodeURIComponent(objectTypeEdit[2]),
    };
  }

  const linkTypeEdit = window.location.pathname.match(/^\/ontologies\/([^/]+)\/link-types\/([^/]+)\/edit\/?$/);
  if (linkTypeEdit?.[1] && linkTypeEdit?.[2]) {
    return {
      name: 'linkTypeEdit',
      ontologyId: decodeURIComponent(linkTypeEdit[1]),
      linkTypeId: decodeURIComponent(linkTypeEdit[2]),
    };
  }

  const match = window.location.pathname.match(/^\/ontologies\/([^/]+)\/?$/);
  if (match?.[1]) {
    return { name: 'workbench', ontologyId: decodeURIComponent(match[1]) };
  }
  return { name: 'home' };
}

export default function App() {
  const ontologyId = useAppStore(s => s.ontologyId);
  const setOntologyId = useAppStore(s => s.setOntologyId);
  const setBranchId = useAppStore(s => s.setBranchId);
  const [route, setRoute] = useState<Route>(() => parseRoute());

  useEffect(() => {
    const syncRoute = () => setRoute(parseRoute());
    window.addEventListener('popstate', syncRoute);
    return () => window.removeEventListener('popstate', syncRoute);
  }, []);

  useEffect(() => {
    if (route.name !== 'home') {
      setOntologyId(route.ontologyId);
      const params = new URLSearchParams(window.location.search);
      setBranchId(params.get('branch') || 'master');
    }
  }, [route, setOntologyId, setBranchId]);

  const openOntology = (item: OntologyResponse) => {
    setOntologyId(item.id);
    navigate(ontologyPath(item.id));
  };

  return (
    <QueryClientProvider client={queryClient}>
      {route.name === 'home' && <OntologyHome currentOntologyId={ontologyId} onOpen={openOntology} />}
      {route.name === 'workbench' && <WorkbenchLayout onHome={() => navigate('/')} />}
      {route.name === 'objectTypeEdit' && <ObjectTypeFullEditor ontologyId={route.ontologyId} objectTypeId={route.objectTypeId} />}
      {route.name === 'linkTypeEdit' && <LinkTypeFullEditor ontologyId={route.ontologyId} linkTypeId={route.linkTypeId} />}
    </QueryClientProvider>
  );
}
