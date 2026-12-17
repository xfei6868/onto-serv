---
name: ontology-workbench-ui
description: Guides UI strategy, layout, components, and interaction design for a Palantir-inspired ontology workbench built with React, TypeScript, Tailwind, @xyflow/react, Zustand, and TanStack Query. Use when redesigning the ontology manager frontend, changing canvas/editor/registry UX, choosing UI libraries, or implementing workbench-style ontology modeling flows.
---

# Ontology Workbench UI

## Purpose

Use this skill to keep the OntoServ frontend consistent as a dense ontology modeling workbench. The target is inspired by Palantir Foundry-style modeling tools: structured, operational, graph-first, and inspector-driven. Do not copy Palantir branding, visual assets, or proprietary UI; borrow the product shape: ontology switcher, entity explorer, graph canvas, right-side inspector, registries, validation, and activity feedback.

## Current Stack

- Keep `React + TypeScript + Vite`.
- Keep `Tailwind CSS` for styling.
- Keep `@xyflow/react` for the graph canvas.
- Keep `Zustand` for local workbench state.
- Keep `TanStack Query` for server state when refactoring data fetching.
- Prefer `lucide-react` for icons.
- Prefer `Radix UI` or `Headless UI` for accessible dialogs, menus, popovers, tabs, and comboboxes.
- Add `sonner` for toast feedback.
- Add `react-hook-form + zod` for complex editors.
- Add `@tanstack/react-table` only when registries need sorting, filtering, column sizing, or bulk actions.

## Product Shape

Build the first screen as the actual workbench, not a landing page.

Use this persistent shell:

- Top workspace bar: ontology switcher, global search, create actions, import/export, snapshots, validation status.
- Left explorer: ObjectTypes, LinkTypes, ActionTypes, Properties, Interfaces, Snapshots grouped by type and namespace.
- Center graph canvas: ontology topology with object nodes, link edges, and action badges/nodes.
- Right inspector: context editor for the selected object, link, action, property, interface, or snapshot.
- Bottom/status strip: save state, API errors, validation warnings, selected entity summary, background task state.

Avoid page-section cards and marketing layout. This is a repeated-use modeling tool, so prioritize scan density, keyboardable controls, fast navigation, and stable panels.

## Visual Language

- Base background: neutral gray or off-white, not a one-hue blue/purple surface.
- Main surfaces: restrained borders, subtle shadows only for overlays.
- Cards: use only for repeated items, modals, and framed tools; do not nest cards.
- Radius: 6-8px for panels and repeated items.
- Typography: compact, clear labels; no hero-scale text inside the app.
- Color semantics:
  - ObjectType: blue
  - LinkType: green
  - ActionType: violet
- Shared Property: slate/gray
  - Interface: amber
  - Error: red
  - Warning/incomplete: amber
  - Valid/saved: green
- Use icons for common commands: plus, trash, save, search, filter, download, upload, history, graph, table, warning.
- Do not use decorative gradient blobs, bokeh, oversized hero banners, or stock-like imagery.

## Canvas Rules

- ObjectType nodes are the primary graph objects. They should show display name, id/namespace, property count, interface status, and warning state.
- LinkType edges should show name and cardinality. Direction must be visible.
- ActionType should appear attached to its target object/link, but remain selectable and editable.
- Selected objects must synchronize with the left explorer and right inspector.
- Provide layout controls: fit view, grid/hierarchical layout, minimap, zoom, and reset.
- Persist layout positions per ontology in local storage or server metadata when available.
- Empty canvas should still be a usable workbench with clear create controls, not an explanatory landing page.

## Inspector Rules

- Use a right-side inspector for all entity detail editing.
- Use tabs when an entity has multiple concerns:
  - ObjectType: Overview, Properties, Interfaces, Links, Actions, Validation.
  - LinkType: Overview, Endpoints, Cardinality, Properties, Validation.
  - ActionType: Overview, Target, Parameters, Preconditions, Effects, Roles.
  - Property: Definition, Validation Rules, References.
  - Interface: Contract, Inheritance, Implementations, Validation.
- Prefer autosave on blur for simple fields, explicit Save for JSON/complex forms.
- Show save state locally: dirty, saving, saved, failed.
- Validate before submission where possible; show backend errors in-place and as toast.
- Do not hide destructive actions, but put them in a clearly separated danger area.

## Explorer and Registries

- The left explorer is for navigation and quick creation.
- Registries are for tabular management and impact analysis.
- Property Registry is a shared property library, not the source of every object field. Most object fields should be local fields created inside the ObjectType inspector.
- Property Registry must show only reusable shared properties: id, name, data type, validation summary, ref count, and references.
- Interface Registry is a reusable bundle of shared properties for ObjectTypes to implement. Interfaces should not contain local object fields.
- Interface Registry must show contract size, parent, implementation count, and compliance status.
- Use filters for namespace, tag, type, and incomplete status.
- Search results should jump to and highlight graph entities.

## Interaction Workflow

For create flows:

1. Create from current context when possible.
2. Open the new entity in the inspector.
3. Highlight it on the graph/explorer.
4. Surface missing required modeling steps as warnings, not blocking errors unless backend invariants require blocking.

For object field flows:

1. Default to local ObjectType fields.
2. Offer shared property references as an explicit secondary action.
3. Use Interface only when multiple ObjectTypes should share the same required shared properties.
4. Do not force users to create a shared property for one-off fields.

For editing flows:

1. Keep the graph visible while editing.
2. Avoid full-page navigation.
3. Update graph labels/status immediately after successful saves.
4. Keep undo/redo local to UI interactions where supported; backend state remains source of truth.

For destructive flows:

1. Check references before deletion.
2. Show referencing objects, links, actions, interfaces, or properties.
3. Prefer blocking deletion over cascade unless the user explicitly chooses a cascade mode.

## Implementation Workflow

When asked to redesign or implement frontend UI:

1. Inspect current `frontend/src` structure and API contracts first.
2. Preserve backend DTO terminology exactly: Ontology, ObjectType, LinkType, ActionType, Property, Interface, Snapshot.
3. Propose or implement changes in vertical slices: shell, explorer, canvas, inspector, registries.
4. Keep data fetching ontology-scoped through `frontend/src/api/client.ts`.
5. Keep components small enough to test and reason about.
6. Run `npm run build` after frontend changes.
7. If a dev server is needed, run Vite and report the local URL.

## Non-Goals

- Do not turn the app into a marketing site.
- Do not introduce a heavy component framework that fights Tailwind and the current code.
- Do not replace `@xyflow/react` unless graph interaction requirements clearly exceed it.
- Do not build mobile-first layouts; this is a desktop modeling workbench.
- Do not use visible instructional text to explain every feature. Prefer discoverable controls, labels, tooltips, and validation state.
