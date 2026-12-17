export function navigate(path: string) {
  window.history.pushState({}, '', path);
  window.dispatchEvent(new PopStateEvent('popstate'));
}

function branchQuery(branchId?: string) {
  return branchId && branchId !== 'master' ? `?branch=${encodeURIComponent(branchId)}` : '';
}

export function ontologyPath(ontologyId: string, branchId?: string) {
  return `/ontologies/${encodeURIComponent(ontologyId)}${branchQuery(branchId)}`;
}

export function objectTypeEditPath(ontologyId: string, id: string, branchId?: string) {
  return `/ontologies/${encodeURIComponent(ontologyId)}/object-types/${encodeURIComponent(id)}/edit${branchQuery(branchId)}`;
}

export function linkTypeEditPath(ontologyId: string, id: string, branchId?: string) {
  return `/ontologies/${encodeURIComponent(ontologyId)}/link-types/${encodeURIComponent(id)}/edit${branchQuery(branchId)}`;
}
