import type { DataType, PropertyBinding, PropertyResponse } from '../../types/ontology';
import type { ReactNode } from 'react';

export const DATA_TYPES: DataType[] = ['STRING', 'INT', 'DATE', 'ENUM', 'ARRAY', 'STRUCT'];
export const ICONS = ['□', '○', '◇', '△', '#', '@', 'A', 'T'];
export const ICON_COLORS = ['#2563eb', '#059669', '#7c3aed', '#d97706', '#dc2626', '#475569'];

export function sharedPropertyId(binding: PropertyBinding) {
  return typeof binding.propertyId === 'string' ? binding.propertyId.trim() : '';
}

export function normalizePropertyBindings(bindings: PropertyBinding[]): PropertyBinding[] {
  return bindings
    .map((binding): PropertyBinding | null => {
      if (!binding) return null;
      const propertyId = sharedPropertyId(binding);
      if (propertyId) {
        return propertyId
          ? {
              ...binding,
              propertyId,
              localId: undefined,
              name: undefined,
              dataType: undefined,
              validationRules: undefined,
              fullTextSearch: undefined,
              description: undefined,
            }
          : null;
      }
      return {
        ...binding,
        propertyId: undefined,
        localId: binding.localId?.trim?.(),
        name: binding.name?.trim?.(),
        description: binding.description?.trim?.() || undefined,
      };
    })
    .filter((binding): binding is PropertyBinding => binding !== null)
    .map((binding, index) => ({ ...binding, position: index }));
}

export function fieldKey(binding: PropertyBinding) {
  return sharedPropertyId(binding) || binding.localId || '';
}

export function fieldLabel(binding: PropertyBinding, shared: PropertyResponse[]) {
  const propertyId = sharedPropertyId(binding);
  if (propertyId) {
    const prop = shared.find(item => item.id === propertyId);
    return prop ? `${prop.name} (${prop.id})` : propertyId;
  }
  return binding.name || binding.localId || 'Untitled field';
}

export function SectionShell({
  id,
  title,
  kicker,
  children,
}: {
  id: string;
  title: string;
  kicker?: string;
  children: ReactNode;
}) {
  return (
    <section id={id} className="border-b border-slate-200 bg-white px-5 py-4">
      <div className="mb-3 flex items-baseline justify-between gap-4">
        <div>
          <h2 className="text-sm font-semibold text-slate-800">{title}</h2>
          {kicker && <div className="mt-0.5 text-xs text-slate-400">{kicker}</div>}
        </div>
      </div>
      {children}
    </section>
  );
}

export function PlaceholderBlock({ title, text }: { title: string; text: string }) {
  return (
    <div className="rounded border border-dashed border-slate-300 bg-slate-50 px-3 py-5">
      <div className="text-xs font-semibold text-slate-600">{title}</div>
      <div className="mt-1 text-xs leading-5 text-slate-400">{text}</div>
    </div>
  );
}
