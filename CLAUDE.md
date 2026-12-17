# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

OntoServ is an ontology metadata management service with a Java/Spring Boot backend and a React/TypeScript frontend. It allows users to define object types, properties, link types, action types, and interfaces within named ontologies, visualize them as a graph, and import/export ontology definitions in JSON or YAML format.

## Backend

### Build & Run

```bash
# Build and run tests (unit tests only, skips *IntegrationTest)
./mvnw clean package

# Run including integration tests (requires Docker for Testcontainers)
./mvnw verify

# Run a single test class
./mvnw test -Dtest=OntologyServiceTest

# Run a single test method
./mvnw test -Dtest=OntologyServiceTest#createOntology_savesOntology

# Start the dev server (uses Testcontainers PostgreSQL via application-dev.yml)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Architecture

**Multi-tenancy (optional, disabled by default):**
- Controlled by `ontoserv.multi-tenancy.enabled` property.
- When enabled, `TenantFilter` reads the `X-Tenant-Id` header and sets a `ThreadLocal` via `TenantContext`. The `TenantAwareDataSource` (extends `AbstractRoutingDataSource`) routes to per-tenant PostgreSQL databases, creating HikariCP pools on demand.
- A separate `sharedDataSource` powers the `SharedDbConfig` JPA config for tenant identity tables (`PlatformUser`, `Tenant`, `PlatformRole`, `UserRole`, `UserTenant`) in `com.ontoserv.entity.shared`.
- Shared Flyway migrations live in `db/migration_shared/` and run after the primary tenant migrations.
- When multi-tenancy is disabled (default), the app runs as a single-tenant service with a `"default"` ontology.

**Layer conventions:**
- `controller/` — REST controllers exposing `/api/` endpoints. Each entity type has its own controller (e.g., `ObjectTypeController`, `PropertyController`).
- `service/` — Interface + Impl pattern (e.g., `OntologyService` / `OntologyServiceImpl`). Services are `@Transactional(readOnly = true)` at the class level, with write methods overriding to `@Transactional`.
- `repository/` — Spring Data JPA repositories. Repository query methods use derived names or `@Query` with native SQL for JSONB operations.
- `entity/` — JPA entities with `@PrePersist`/`@PreUpdate` lifecycle callbacks for `createdAt`/`updatedAt`. JSONB columns use `@JdbcTypeCode(SqlTypes.JSON)` annotations.
- `dto/` — Java records for request/response DTOs. Validation annotations on request DTOs.
- `mapper/` — Simple mapper classes that convert entities to response DTOs (not MapStruct).
- `enums/` — Shared enums: `DataType`, `Cardinality`, `Semantic`, `TargetType`.
- `exception/` — Specific not-found and duplicate exceptions plus a `GlobalExceptionHandler` (`@RestControllerAdvice`).

**Domain model (all scoped to an ontology):**
- `Ontology` — top-level container, string ID.
- `Property` — typed field definition (`DataType`), with `validationRules` (JSONB) and a `refCount` tracker.
- `InterfaceDef` — named contract requiring a list of property IDs, supports parent interface inheritance via `parentInterfaceId`.
- `ObjectType` — the central entity representing a business object. Has `propertyBindings` (JSONB list of `PropertyBinding`), `implementedInterfaceIds` (JSONB), tags, namespace, `primaryKey`, `titleKey`.
- `LinkType` — directed relationship between two ObjectTypes, with cardinality, semantics, and optional property bindings.
- `ActionType` — operation definition targeting either an ObjectType or LinkType, with parameters, preconditions, effects, and required roles.
- `OntologySnapshot` — versioned export/snapshot of an ontology's full definition set.

**Flyway migrations:** Numbered sequentially in `db/migration/` (V1 through V16), managed by Flyway with `ddl-auto: validate` in Hibernate.

**Testing:**
- Unit tests: `*ServiceTest` classes use Mockito with `@ExtendWith(MockitoExtension.class)`.
- Integration tests: `*IntegrationTest` classes use Testcontainers PostgreSQL (16-alpine) via `jdbc:tc:...` JDBC URLs in `application-test.yml`. These are excluded from surefire and run with failsafe (`mvn verify`).
- The `TestcontainersConfiguration` marker class is imported by integration tests.

## Frontend

### Commands

```bash
cd frontend
npm run dev      # Start Vite dev server (proxies /api to localhost:8080)
npm run build    # Type-check and production build
npm run lint     # ESLint
```

### Architecture

- **Framework:** React 19 + TypeScript 6 + Vite 8
- **Styling:** Tailwind CSS 4 via `@tailwindcss/vite` plugin
- **State management:** Zustand for global state (two stores: `app.ts` for current ontology ID, `canvas.ts` for graph data and selection)
- **Data fetching:** TanStack React Query (`@tanstack/react-query`) with `staleTime: 30_000` and `retry: 1`
- **Graph visualization:** `@xyflow/react` (React Flow 12) with `dagre` for layout

**Routing (client-side, no library):**
- Manual path-based routing in `App.tsx` using regex matching on `window.location.pathname`.
- Routes: `/` (home), `/ontologies/:id` (workbench), `/ontologies/:id/object-types/:otId/edit`, `/ontologies/:id/link-types/:ltId/edit`.
- Navigation helper in `navigation.ts` uses `history.pushState`.

**Component organization:**
- `components/canvas/` — React Flow graph canvas and custom node renderers
- `components/workbench/` — Main workbench layout: `OntologyExplorer` (left sidebar), `GraphCanvas` (center), `InspectorPanel` (right sidebar), `WorkbenchStatusBar` (bottom)
- `components/panels/` — Detail/editor panels for ObjectType, LinkType, and ActionType
- `components/editors/` — Full-page editors for ObjectType and LinkType
- `components/modals/` — Modal dialogs (PropertyRegistry, InterfaceRegistry, SnapshotManager, StatsPanel, ImportModal)
- `components/toolbar/` — Top toolbar with search and action buttons
- `components/home/` — Ontology listing/home screen

**API client (`api/client.ts`):**
- Thin wrapper around `fetch` with error handling. All requests prefixed with `/api` (proxied to backend by Vite in dev).
- Each entity type exported as a namespace (e.g., `objectTypes`, `properties`, `interfaces`) with CRUD + list methods.
- The ontology-scoped endpoints pull the current ontology ID from the Zustand store.

**Type definitions (`types/ontology.ts`):**
- Single file containing all TypeScript interfaces, enums, request/response DTOs, and a `validateObjectType` utility function. Mirrors the backend DTOs.

**Graph layout (`engine/layout.ts`):**
- Uses `dagre` to auto-layout nodes in the graph canvas.

## Key Configuration

- **`application.yml`** — Default config pointing to local PostgreSQL on port 5432 with `DB_PASSWORD` env var
- **`application-dev.yml`** — Dev profile using Testcontainers PostgreSQL (auto-started, no local DB needed)
- **`application-test.yml`** — Test profile, same Testcontainers approach
- **`vite.config.ts`** — Proxies `/api` to `http://localhost:8080` during frontend development
