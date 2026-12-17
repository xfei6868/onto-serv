// ---- Enums ----

export type DataType = 'STRING' | 'INT' | 'DATE' | 'ENUM' | 'ARRAY' | 'STRUCT';

export type Cardinality = 'ONE_TO_ONE' | 'ONE_TO_MANY' | 'MANY_TO_MANY';

export type Semantic = 'AGGREGATION' | 'COMPOSITION' | 'NONE';

export type TargetType = 'OBJECT_TYPE' | 'LINK_TYPE';

// ---- Primitives ----

export interface PropertyBinding {
  propertyId?: string;
  localId?: string;
  name?: string;
  dataType?: DataType;
  validationRules?: Record<string, unknown>;
  position?: number;
  fullTextSearch?: boolean;
  description?: string;
  overrideRequired?: boolean;
  overrideDefault?: unknown;
  overrideIndex?: boolean;
}

export interface ActionParameter {
  name: string;
  propertyId: string;
  required?: boolean;
  defaultValue?: unknown;
}

export interface SearchResult {
  type: 'OBJECT_TYPE' | 'LINK_TYPE' | 'ACTION_TYPE';
  id: string;
  name: string;
  description?: string;
}

export interface OntologyResponse {
  id: string;
  name: string;
  description?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateOntologyRequest {
  id: string;
  name: string;
  description?: string;
}

export interface UpdateOntologyRequest {
  name: string;
  description?: string;
}

export interface OntologyBranchResponse {
  id: string;
  ontologyId: string;
  displayName: string;
  description?: string;
  baseBranchId?: string;
  master: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export interface CreateOntologyBranchRequest {
  id: string;
  displayName: string;
  description?: string;
  baseBranchId?: string;
}

export interface MergeCheckResult {
  id: string;
  label: string;
  status: 'PASS' | 'FAIL' | string;
  detail: string;
}

export interface MergeProposalResponse {
  id: number;
  ontologyId: string;
  sourceBranchId: string;
  targetBranchId: string;
  status: 'READY' | 'BLOCKED' | 'MERGED' | string;
  message?: string;
  checks: MergeCheckResult[];
  createdAt: string;
  updatedAt: string;
}

export interface ReferenceEntry {
  type: 'OBJECT_TYPE' | 'LINK_TYPE' | 'ACTION_TYPE';
  id: string;
  name: string;
}

export interface InterfaceImplementationEntry {
  objectTypeId: string;
  objectTypeName: string;
  compliant: boolean;
  missingPropertyIds: string[];
}

// ---- Request DTOs ----

export interface CreatePropertyRequest {
  id: string;
  name: string;
  dataType: DataType;
  validationRules?: Record<string, unknown>;
}

export interface UpdatePropertyRequest {
  name: string;
  validationRules?: Record<string, unknown>;
}

export interface CreateInterfaceRequest {
  id: string;
  name: string;
  description?: string;
  parentInterfaceId?: string;
  requiredPropertyIds?: string[];
}

export interface UpdateInterfaceRequest {
  name: string;
  description?: string;
  parentInterfaceId?: string;
  requiredPropertyIds?: string[];
}

export interface CreateObjectTypeRequest {
  id: string;
  displayName: string;
  description?: string;
  icon?: string;
  iconColor?: string;
  propertyBindings?: PropertyBinding[];
  implementedInterfaceIds?: string[];
  primaryKey?: string;
  titleKey?: string;
  projectPath?: string;
  namespace?: string;
  tags?: string[];
}

export interface UpdateObjectTypeRequest {
  id?: string;
  displayName: string;
  description?: string;
  icon?: string;
  iconColor?: string;
  propertyBindings?: PropertyBinding[];
  implementedInterfaceIds?: string[];
  primaryKey?: string;
  titleKey?: string;
  projectPath?: string;
  namespace?: string;
  tags?: string[];
}

export interface CreateLinkTypeRequest {
  id: string;
  name: string;
  sourceObjectTypeId: string;
  targetObjectTypeId: string;
  cardinality?: Cardinality;
  reverseName?: string;
  bidirectional?: boolean;
  semantic?: Semantic;
  propertyBindings?: PropertyBinding[];
}

export interface UpdateLinkTypeRequest {
  name: string;
  sourceObjectTypeId?: string;
  targetObjectTypeId?: string;
  cardinality?: Cardinality;
  reverseName?: string;
  bidirectional?: boolean;
  semantic?: Semantic;
  propertyBindings?: PropertyBinding[];
}

export interface CreateActionTypeRequest {
  id: string;
  name: string;
  description?: string;
  targetType: TargetType;
  targetId: string;
  parameters?: ActionParameter[];
  precondition?: Record<string, unknown>;
  effect?: Record<string, unknown>;
  requiredRoles?: string[];
}

export interface UpdateActionTypeRequest {
  name: string;
  description?: string;
  targetType?: TargetType;
  targetId?: string;
  parameters?: ActionParameter[];
  precondition?: Record<string, unknown>;
  effect?: Record<string, unknown>;
  requiredRoles?: string[];
}

// ---- Response DTOs ----

export interface PropertyResponse {
  id: string;
  name: string;
  dataType: DataType;
  validationRules: Record<string, unknown>;
  refCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface InterfaceResponse {
  id: string;
  name: string;
  description?: string;
  parentInterfaceId?: string;
  requiredPropertyIds: string[];
  expandedRequiredPropertyIds: string[];
  interfaceStatus?: string;
  refCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface ObjectTypeResponse {
  id: string;
  displayName: string;
  description?: string;
  icon?: string;
  iconColor?: string;
  propertyBindings: PropertyBinding[];
  implementedInterfaceIds: string[];
  primaryKey?: string;
  titleKey?: string;
  projectPath?: string;
  namespace?: string;
  tags: string[];
  createdAt: string;
  updatedAt: string;
}

export interface LinkTypeResponse {
  id: string;
  name: string;
  sourceObjectTypeId: string;
  targetObjectTypeId: string;
  cardinality: Cardinality;
  reverseName?: string;
  bidirectional: boolean;
  semantic: Semantic;
  propertyBindings: PropertyBinding[];
  createdAt: string;
  updatedAt: string;
}

export interface ActionTypeResponse {
  id: string;
  name: string;
  description?: string;
  targetType: TargetType;
  targetId: string;
  parameters: ActionParameter[];
  precondition?: Record<string, unknown>;
  effect?: Record<string, unknown>;
  requiredRoles: string[];
  createdAt: string;
  updatedAt: string;
}

export interface InterfaceStatusResponse {
  interfaceId: string;
  interfaceName: string;
  compliant: boolean;
  missingPropertyIds: string[];
}

export interface InterfaceImplementationsResponse {
  interfaceId: string;
  interfaceName: string;
  implementedBy: InterfaceImplementationEntry[];
}

export interface PropertyReferencesResponse {
  propertyId: string;
  referencedBy: ReferenceEntry[];
}

export interface ObjectTypeLinksResponse {
  objectTypeId: string;
  incoming: LinkTypeResponse[];
  outgoing: LinkTypeResponse[];
}

export interface ObjectTypeActionsResponse {
  objectTypeId: string;
  actions: ActionTypeResponse[];
}

export interface GraphResponse {
  objectTypes: ObjectTypeResponse[];
  linkTypes: LinkTypeResponse[];
  actionTypes: ActionTypeResponse[];
}

export interface SearchResponse {
  results: SearchResult[];
}

export interface StatsResponse {
  propertyCount: number;
  interfaceCount: number;
  objectTypeCount: number;
  linkTypeCount: number;
  actionTypeCount: number;
}

// ---- Pagination ----

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

// ---- Export/Import ----

export interface OntologyExport {
  version: string;
  properties: CreatePropertyRequest[];
  interfaces: CreateInterfaceRequest[];
  objectTypes: CreateObjectTypeRequest[];
  linkTypes: CreateLinkTypeRequest[];
  actionTypes: CreateActionTypeRequest[];
}

// ---- Snapshot ----

export interface CreateSnapshotRequest {
  versionLabel: string;
  description?: string;
}

export interface SnapshotResponse {
  id: number;
  versionLabel: string;
  description?: string;
  createdAt: string;
  data: OntologyExport;
}

// ---- Canvas ----

export interface NodePosition {
  x: number;
  y: number;
}

export interface CanvasNode {
  id: string;
  type: 'OBJECT_TYPE' | 'LINK_TYPE' | 'ACTION_TYPE';
  position: NodePosition;
  data: ObjectTypeResponse | LinkTypeResponse | ActionTypeResponse;
}

// ---- Validation ----

export interface ValidationResult {
  valid: boolean;
  warnings: string[];
}

export function validateObjectType(ot: ObjectTypeResponse): ValidationResult {
  const warnings: string[] = [];
  if (!ot.propertyBindings || ot.propertyBindings.length === 0) {
    warnings.push('No fields configured');
  }
  if (!ot.primaryKey) {
    warnings.push('Primary key not selected');
  }
  if (!ot.titleKey) {
    warnings.push('Title key not selected');
  }
  if (!ot.description) {
    warnings.push('Description missing');
  }
  return { valid: warnings.length === 0, warnings };
}
