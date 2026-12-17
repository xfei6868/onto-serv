import type {
  CreateObjectTypeRequest, UpdateObjectTypeRequest, ObjectTypeResponse,
  CreatePropertyRequest, UpdatePropertyRequest, PropertyResponse,
  CreateInterfaceRequest, UpdateInterfaceRequest, InterfaceResponse,
  CreateLinkTypeRequest, UpdateLinkTypeRequest, LinkTypeResponse,
  CreateActionTypeRequest, UpdateActionTypeRequest, ActionTypeResponse,
  GraphResponse, SearchResponse, ObjectTypeLinksResponse,
  ObjectTypeActionsResponse, InterfaceImplementationsResponse,
  PropertyReferencesResponse, InterfaceStatusResponse,
  StatsResponse, OntologyExport,
  CreateSnapshotRequest, SnapshotResponse,
  PagedResponse,
  DataType, TargetType,
  CreateOntologyRequest, UpdateOntologyRequest, OntologyResponse,
  CreateOntologyBranchRequest, OntologyBranchResponse,
  MergeProposalResponse,
} from '../types/ontology';
import { getCurrentBranchId, getCurrentOntologyId } from '../store/app';

const BASE = '/api';

function ontologyBase(ontologyId = getCurrentOntologyId()) {
  return `/ontologies/${encodeURIComponent(ontologyId)}`;
}

function withBranch(url: string, branchId = getCurrentBranchId()) {
  if (!branchId || branchId === 'master') return url;
  const join = url.includes('?') ? '&' : '?';
  return `${url}${join}branch=${encodeURIComponent(branchId)}`;
}

async function request<T>(url: string, options?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${url}`, {
    headers: { 'Content-Type': 'application/json', ...options?.headers },
    ...options,
  });
  if (!res.ok) {
    const body = await res.text();
    let detail = body;
    try { detail = JSON.parse(body).detail ?? body; } catch { /* ok */ }
    throw new Error(detail);
  }
  if (res.status === 204) return undefined as T;
  return res.json();
}

// ---- ObjectTypes ----

export const objectTypes = {
  create: (req: CreateObjectTypeRequest) =>
    request<ObjectTypeResponse>(withBranch(`${ontologyBase()}/object-types`), { method: 'POST', body: JSON.stringify(req) }),

  get: (id: string) =>
    request<ObjectTypeResponse>(withBranch(`${ontologyBase()}/object-types/${encodeURIComponent(id)}`)),

  update: (id: string, req: UpdateObjectTypeRequest) =>
    request<ObjectTypeResponse>(withBranch(`${ontologyBase()}/object-types/${encodeURIComponent(id)}`), { method: 'PUT', body: JSON.stringify(req) }),

  delete: (id: string) =>
    request<void>(withBranch(`${ontologyBase()}/object-types/${encodeURIComponent(id)}`), { method: 'DELETE' }),

  list: (params?: { namespace?: string; tags?: string[]; page?: number; size?: number }) => {
    const sp = new URLSearchParams();
    if (params?.namespace) sp.set('namespace', params.namespace);
    if (params?.tags?.length) params.tags.forEach(t => sp.append('tags', t));
    if (params?.page !== undefined) sp.set('page', String(params.page));
    if (params?.size !== undefined) sp.set('size', String(params.size));
    const qs = sp.toString();
    return request<PagedResponse<ObjectTypeResponse>>(withBranch(`${ontologyBase()}/object-types${qs ? '?' + qs : ''}`));
  },

  getInterfaces: (id: string) =>
    request<InterfaceStatusResponse[]>(`${ontologyBase()}/object-types/${encodeURIComponent(id)}/interfaces`),

  setInterfaces: (id: string, interfaceIds: string[]) =>
    request<InterfaceStatusResponse[]>(`${ontologyBase()}/object-types/${encodeURIComponent(id)}/interfaces`, {
      method: 'PUT', body: JSON.stringify({ interfaceIds }),
    }),

  getLinks: (id: string, direction?: string) =>
    request<ObjectTypeLinksResponse>(withBranch(`${ontologyBase()}/object-types/${encodeURIComponent(id)}/links${direction ? '?direction=' + direction : ''}`)),

  getActions: (id: string) =>
    request<ObjectTypeActionsResponse>(withBranch(`${ontologyBase()}/object-types/${encodeURIComponent(id)}/actions`)),
};

// ---- Properties ----

export const properties = {
  create: (req: CreatePropertyRequest) =>
    request<PropertyResponse>(`${ontologyBase()}/properties`, { method: 'POST', body: JSON.stringify(req) }),

  get: (id: string) =>
    request<PropertyResponse>(`${ontologyBase()}/properties/${encodeURIComponent(id)}`),

  update: (id: string, req: UpdatePropertyRequest) =>
    request<PropertyResponse>(`${ontologyBase()}/properties/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(req) }),

  delete: (id: string) =>
    request<void>(`${ontologyBase()}/properties/${encodeURIComponent(id)}`, { method: 'DELETE' }),

  list: (params?: { dataType?: DataType; page?: number; size?: number }) => {
    const sp = new URLSearchParams();
    if (params?.dataType) sp.set('dataType', params.dataType);
    if (params?.page !== undefined) sp.set('page', String(params.page));
    if (params?.size !== undefined) sp.set('size', String(params.size));
    const qs = sp.toString();
    return request<PagedResponse<PropertyResponse>>(`${ontologyBase()}/properties${qs ? '?' + qs : ''}`);
  },

  getReferences: (id: string) =>
    request<PropertyReferencesResponse>(`${ontologyBase()}/properties/${encodeURIComponent(id)}/references`),
};

// ---- Interfaces ----

export const interfaces = {
  create: (req: CreateInterfaceRequest) =>
    request<InterfaceResponse>(`${ontologyBase()}/interfaces`, { method: 'POST', body: JSON.stringify(req) }),

  get: (id: string) =>
    request<InterfaceResponse>(`${ontologyBase()}/interfaces/${encodeURIComponent(id)}`),

  update: (id: string, req: UpdateInterfaceRequest) =>
    request<InterfaceResponse>(`${ontologyBase()}/interfaces/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(req) }),

  delete: (id: string) =>
    request<void>(`${ontologyBase()}/interfaces/${encodeURIComponent(id)}`, { method: 'DELETE' }),

  list: (params?: { page?: number; size?: number }) => {
    const sp = new URLSearchParams();
    if (params?.page !== undefined) sp.set('page', String(params.page));
    if (params?.size !== undefined) sp.set('size', String(params.size));
    const qs = sp.toString();
    return request<PagedResponse<InterfaceResponse>>(`${ontologyBase()}/interfaces${qs ? '?' + qs : ''}`);
  },

  getImplementations: (id: string) =>
    request<InterfaceImplementationsResponse>(`${ontologyBase()}/interfaces/${encodeURIComponent(id)}/implementations`),
};

// ---- LinkTypes ----

export const linkTypes = {
  create: (req: CreateLinkTypeRequest) =>
    request<LinkTypeResponse>(withBranch(`${ontologyBase()}/link-types`), { method: 'POST', body: JSON.stringify(req) }),

  get: (id: string) =>
    request<LinkTypeResponse>(withBranch(`${ontologyBase()}/link-types/${encodeURIComponent(id)}`)),

  update: (id: string, req: UpdateLinkTypeRequest) =>
    request<LinkTypeResponse>(withBranch(`${ontologyBase()}/link-types/${encodeURIComponent(id)}`), { method: 'PUT', body: JSON.stringify(req) }),

  delete: (id: string) =>
    request<void>(withBranch(`${ontologyBase()}/link-types/${encodeURIComponent(id)}`), { method: 'DELETE' }),

  list: (params?: { sourceObjectTypeId?: string; targetObjectTypeId?: string; page?: number; size?: number }) => {
    const sp = new URLSearchParams();
    if (params?.sourceObjectTypeId) sp.set('sourceObjectTypeId', params.sourceObjectTypeId);
    if (params?.targetObjectTypeId) sp.set('targetObjectTypeId', params.targetObjectTypeId);
    if (params?.page !== undefined) sp.set('page', String(params.page));
    if (params?.size !== undefined) sp.set('size', String(params.size));
    const qs = sp.toString();
    return request<PagedResponse<LinkTypeResponse>>(withBranch(`${ontologyBase()}/link-types${qs ? '?' + qs : ''}`));
  },
};

// ---- ActionTypes ----

export const actionTypes = {
  create: (req: CreateActionTypeRequest) =>
    request<ActionTypeResponse>(withBranch(`${ontologyBase()}/action-types`), { method: 'POST', body: JSON.stringify(req) }),

  get: (id: string) =>
    request<ActionTypeResponse>(withBranch(`${ontologyBase()}/action-types/${encodeURIComponent(id)}`)),

  update: (id: string, req: UpdateActionTypeRequest) =>
    request<ActionTypeResponse>(withBranch(`${ontologyBase()}/action-types/${encodeURIComponent(id)}`), { method: 'PUT', body: JSON.stringify(req) }),

  delete: (id: string) =>
    request<void>(withBranch(`${ontologyBase()}/action-types/${encodeURIComponent(id)}`), { method: 'DELETE' }),

  list: (params?: { targetType?: TargetType; targetId?: string; page?: number; size?: number }) => {
    const sp = new URLSearchParams();
    if (params?.targetType) sp.set('targetType', params.targetType);
    if (params?.targetId) sp.set('targetId', params.targetId);
    if (params?.page !== undefined) sp.set('page', String(params.page));
    if (params?.size !== undefined) sp.set('size', String(params.size));
    const qs = sp.toString();
    return request<PagedResponse<ActionTypeResponse>>(withBranch(`${ontologyBase()}/action-types${qs ? '?' + qs : ''}`));
  },
};

// ---- Ontologies and ontology operations ----

export const ontology = {
  create: (req: CreateOntologyRequest) =>
    request<OntologyResponse>('/ontologies', { method: 'POST', body: JSON.stringify(req) }),

  list: () =>
    request<OntologyResponse[]>('/ontologies'),

  get: (id: string) =>
    request<OntologyResponse>(`/ontologies/${encodeURIComponent(id)}`),

  update: (id: string, req: UpdateOntologyRequest) =>
    request<OntologyResponse>(`/ontologies/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(req) }),

  delete: (id: string) =>
    request<void>(`/ontologies/${encodeURIComponent(id)}`, { method: 'DELETE' }),

  listBranches: () =>
    request<OntologyBranchResponse[]>(`${ontologyBase()}/branches`),

  createBranch: (req: CreateOntologyBranchRequest) =>
    request<OntologyBranchResponse>(`${ontologyBase()}/branches`, { method: 'POST', body: JSON.stringify(req) }),

  deleteBranch: (id: string) =>
    request<void>(`${ontologyBase()}/branches/${encodeURIComponent(id)}`, { method: 'DELETE' }),

  listMergeProposals: (branchId?: string) =>
    request<MergeProposalResponse[]>(`${ontologyBase()}/merge-proposals${branchId ? `?branch=${encodeURIComponent(branchId)}` : ''}`),

  createMergeProposal: (branchId: string, message?: string) =>
    request<MergeProposalResponse>(`${ontologyBase()}/branches/${encodeURIComponent(branchId)}/merge-proposals`, {
      method: 'POST',
      body: JSON.stringify({ message }),
    }),

  applyMergeProposal: (proposalId: number) =>
    request<MergeProposalResponse>(`${ontologyBase()}/merge-proposals/${proposalId}/apply`, { method: 'POST' }),

  graph: (params?: { namespace?: string; tags?: string }) => {
    const sp = new URLSearchParams();
    if (params?.namespace) sp.set('namespace', params.namespace);
    if (params?.tags) sp.set('tags', params.tags);
    const qs = sp.toString();
    return request<GraphResponse>(withBranch(`${ontologyBase()}/graph${qs ? '?' + qs : ''}`));
  },

  search: (q: string, type?: string) => {
    const sp = new URLSearchParams({ q });
    if (type) sp.set('type', type);
    return request<SearchResponse>(withBranch(`${ontologyBase()}/search?${sp}`));
  },

  subgraph: (objectTypeId: string, depth?: number) => {
    const sp = new URLSearchParams({ object_type_id: objectTypeId });
    if (depth !== undefined) sp.set('depth', String(depth));
    return request<GraphResponse>(`${ontologyBase()}/subgraph?${sp}`);
  },

  export: (format: 'json' | 'yaml' = 'json') => {
    if (format === 'yaml') {
      return fetch(`${BASE}${ontologyBase()}/export?format=yaml`).then(r => r.text());
    }
    return request<OntologyExport>(`${ontologyBase()}/export?format=json`);
  },

  import: (data: OntologyExport | string, strategy: 'merge' | 'replace' = 'merge') => {
    const body = typeof data === 'string' ? data : JSON.stringify(data);
    return request<void>(`${ontologyBase()}/import?strategy=${strategy}`, { method: 'POST', body });
  },
};

// ---- Snapshots ----

export const snapshots = {
  create: (req: CreateSnapshotRequest) =>
    request<SnapshotResponse>(`${ontologyBase()}/snapshots`, { method: 'POST', body: JSON.stringify(req) }),

  list: () =>
    request<SnapshotResponse[]>(`${ontologyBase()}/snapshots`),

  get: (id: number) =>
    request<SnapshotResponse>(`${ontologyBase()}/snapshots/${id}`),
};

// ---- Stats ----

export const stats = {
  get: () => request<StatsResponse>(`${ontologyBase()}/stats`),
};
