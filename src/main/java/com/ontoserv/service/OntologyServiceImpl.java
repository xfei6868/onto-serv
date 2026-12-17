package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.*;
import com.ontoserv.enums.TargetType;
import com.ontoserv.exception.DuplicateOntologyException;
import com.ontoserv.exception.OntologyNotFoundException;
import com.ontoserv.mapper.ActionTypeMapper;
import com.ontoserv.mapper.LinkTypeMapper;
import com.ontoserv.mapper.ObjectTypeMapper;
import com.ontoserv.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OntologyServiceImpl implements OntologyService {

    private final ObjectTypeRepository objectTypeRepository;
    private final LinkTypeRepository linkTypeRepository;
    private final ActionTypeRepository actionTypeRepository;
    private final PropertyRepository propertyRepository;
    private final InterfaceRepository interfaceRepository;
    private final OntologyRepository ontologyRepository;
    private final OntologySnapshotRepository ontologySnapshotRepository;
    private final ObjectTypeMapper objectTypeMapper;
    private final LinkTypeMapper linkTypeMapper;
    private final ActionTypeMapper actionTypeMapper;
    private final PropertyService propertyService;
    private final InterfaceService interfaceService;
    private final ObjectTypeService objectTypeService;
    private final LinkTypeService linkTypeService;
    private final ActionTypeService actionTypeService;

    public OntologyServiceImpl(ObjectTypeRepository objectTypeRepository, LinkTypeRepository linkTypeRepository,
                                ActionTypeRepository actionTypeRepository, PropertyRepository propertyRepository,
                                InterfaceRepository interfaceRepository, OntologyRepository ontologyRepository,
                                OntologySnapshotRepository ontologySnapshotRepository,
                                ObjectTypeMapper objectTypeMapper, LinkTypeMapper linkTypeMapper, ActionTypeMapper actionTypeMapper,
                                PropertyService propertyService, InterfaceService interfaceService,
                                ObjectTypeService objectTypeService, LinkTypeService linkTypeService,
                                ActionTypeService actionTypeService) {
        this.objectTypeRepository = objectTypeRepository;
        this.linkTypeRepository = linkTypeRepository;
        this.actionTypeRepository = actionTypeRepository;
        this.propertyRepository = propertyRepository;
        this.interfaceRepository = interfaceRepository;
        this.ontologyRepository = ontologyRepository;
        this.ontologySnapshotRepository = ontologySnapshotRepository;
        this.objectTypeMapper = objectTypeMapper;
        this.linkTypeMapper = linkTypeMapper;
        this.actionTypeMapper = actionTypeMapper;
        this.propertyService = propertyService;
        this.interfaceService = interfaceService;
        this.objectTypeService = objectTypeService;
        this.linkTypeService = linkTypeService;
        this.actionTypeService = actionTypeService;
    }

    @Override
    @Transactional
    public OntologyResponse createOntology(CreateOntologyRequest request) {
        if (ontologyRepository.existsById(request.id())) {
            throw new DuplicateOntologyException(request.id());
        }
        Ontology ontology = ontologyRepository.save(new Ontology(request.id(), request.name(), request.description()));
        return toOntologyResponse(ontology);
    }

    @Override
    public OntologyResponse getOntology(String ontologyId) {
        return ontologyRepository.findById(ontologyId)
                .map(this::toOntologyResponse)
                .orElseThrow(() -> new OntologyNotFoundException(ontologyId));
    }

    @Override
    public List<OntologyResponse> listOntologies() {
        return ontologyRepository.findAllByOrderByNameAsc().stream()
                .map(this::toOntologyResponse)
                .toList();
    }

    @Override
    @Transactional
    public OntologyResponse updateOntology(String ontologyId, UpdateOntologyRequest request) {
        Ontology ontology = ontologyRepository.findById(ontologyId)
                .orElseThrow(() -> new OntologyNotFoundException(ontologyId));
        ontology.setName(request.name());
        ontology.setDescription(request.description());
        return toOntologyResponse(ontologyRepository.save(ontology));
    }

    @Override
    @Transactional
    public void deleteOntology(String ontologyId) {
        Ontology ontology = ontologyRepository.findById(ontologyId)
                .orElseThrow(() -> new OntologyNotFoundException(ontologyId));
        actionTypeRepository.deleteAll(actionTypeRepository.findByOntologyId(ontologyId));
        linkTypeRepository.deleteAll(linkTypeRepository.findByOntologyId(ontologyId));
        objectTypeRepository.deleteAll(objectTypeRepository.findByOntologyId(ontologyId));
        interfaceRepository.deleteAll(interfaceRepository.findByOntologyId(ontologyId));
        propertyRepository.deleteAll(propertyRepository.findByOntologyId(ontologyId));
        ontologySnapshotRepository.deleteAll(ontologySnapshotRepository.findByOntologyIdOrderByCreatedAtDesc(ontologyId));
        ontologyRepository.delete(ontology);
    }

    @Override
    public GraphResponse getGraph(String ontologyId, String namespace, String tags) {
        List<ObjectType> objectTypes = fetchObjectTypes(ontologyId, namespace, tags);
        var objectTypeResponses = objectTypes.stream().map(objectTypeMapper::toResponse).toList();
        Set<String> otIds = objectTypes.stream().map(ObjectType::getId).collect(Collectors.toSet());

        List<LinkType> allLinks = linkTypeRepository.findByOntologyId(ontologyId);
        List<LinkType> filteredLinks;
        if (!otIds.isEmpty() && (namespace != null || tags != null)) {
            filteredLinks = allLinks.stream()
                    .filter(lt -> otIds.contains(lt.getSourceObjectTypeId()) || otIds.contains(lt.getTargetObjectTypeId()))
                    .toList();
        } else {
            filteredLinks = allLinks;
        }
        var linkTypeResponses = filteredLinks.stream().map(linkTypeMapper::toResponse).toList();

        List<ActionType> allActions = actionTypeRepository.findByOntologyId(ontologyId);
        List<ActionType> filteredActions;
        if (!otIds.isEmpty() && (namespace != null || tags != null)) {
            filteredActions = allActions.stream()
                    .filter(at -> otIds.contains(at.getTargetId()))
                    .toList();
        } else {
            filteredActions = allActions;
        }
        var actionTypeResponses = filteredActions.stream().map(actionTypeMapper::toResponse).toList();

        return new GraphResponse(objectTypeResponses, linkTypeResponses, actionTypeResponses);
    }

    @Override
    public SearchResponse search(String ontologyId, String keyword, String type) {
        if (keyword == null || keyword.isBlank()) {
            return new SearchResponse(List.of());
        }
        String kw = keyword.toLowerCase();
        List<SearchResult> results = new ArrayList<>();

        if (type == null || "object_type".equalsIgnoreCase(type)) {
            objectTypeRepository.findByOntologyId(ontologyId).stream()
                    .filter(ot -> matches(ot.getDisplayName(), kw) || matches(ot.getDescription(), kw))
                    .forEach(ot -> results.add(new SearchResult("OBJECT_TYPE", ot.getId(), ot.getDisplayName(), ot.getDescription())));
        }
        if (type == null || "link_type".equalsIgnoreCase(type)) {
            linkTypeRepository.findByOntologyId(ontologyId).stream()
                    .filter(lt -> matches(lt.getName(), kw))
                    .forEach(lt -> results.add(new SearchResult("LINK_TYPE", lt.getId(), lt.getName(), null)));
        }
        if (type == null || "action_type".equalsIgnoreCase(type)) {
            actionTypeRepository.findByOntologyId(ontologyId).stream()
                    .filter(at -> matches(at.getName(), kw) || matches(at.getDescription(), kw))
                    .forEach(at -> results.add(new SearchResult("ACTION_TYPE", at.getId(), at.getName(), at.getDescription())));
        }
        return new SearchResponse(results);
    }

    @Override
    public PagedResponse<ObjectTypeResponse> getObjects(String ontologyId, String namespace, String tags, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        List<String> tagList = (tags != null && !tags.isBlank())
                ? Arrays.asList(tags.split(","))
                : null;

        var pageResult = fetchObjectTypesPage(ontologyId, namespace, tagList, pageable);
        var content = pageResult.getContent().stream().map(objectTypeMapper::toResponse).toList();
        return new PagedResponse<>(content, pageResult.getNumber(), pageResult.getSize(),
                pageResult.getTotalElements(), pageResult.getTotalPages());
    }

    @Override
    public GraphResponse getSubgraph(String ontologyId, String objectTypeId, int depth) {
        if (depth < 0) depth = 0;
        if (depth > 10) depth = 10; // safety cap

        Set<String> visitedOtIds = new LinkedHashSet<>();
        Set<String> includedLinkIds = new LinkedHashSet<>();
        Set<String> includedActionIds = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        Map<String, Integer> levels = new HashMap<>();

        queue.add(objectTypeId);
        levels.put(objectTypeId, 0);
        visitedOtIds.add(objectTypeId);

        while (!queue.isEmpty()) {
            String currentOtId = queue.poll();
            int currentLevel = levels.get(currentOtId);
            if (currentLevel >= depth) continue;

            // Find all LinkTypes connected to this ObjectType
            for (LinkType lt : linkTypeRepository.findByOntologyId(ontologyId)) {
                if (lt.getSourceObjectTypeId().equals(currentOtId) || lt.getTargetObjectTypeId().equals(currentOtId)) {
                    includedLinkIds.add(lt.getId());
                    String otherEnd = lt.getSourceObjectTypeId().equals(currentOtId)
                            ? lt.getTargetObjectTypeId() : lt.getSourceObjectTypeId();
                    if (!visitedOtIds.contains(otherEnd)) {
                        visitedOtIds.add(otherEnd);
                        levels.put(otherEnd, currentLevel + 1);
                        queue.add(otherEnd);
                    }
                }
            }

            // Find ActionTypes bound to this ObjectType
            var pageable = PageRequest.of(0, Integer.MAX_VALUE);
            for (ActionType at : actionTypeRepository.findByOntologyIdAndTargetTypeAndTargetId(
                    ontologyId, TargetType.OBJECT_TYPE, currentOtId, pageable).getContent()) {
                includedActionIds.add(at.getId());
            }
        }

        List<ObjectTypeResponse> ots = visitedOtIds.stream()
                .map(id -> objectTypeRepository.findById(id).map(objectTypeMapper::toResponse).orElse(null))
                .filter(Objects::nonNull)
                .toList();

        List<LinkTypeResponse> lts = includedLinkIds.stream()
                .map(id -> linkTypeRepository.findById(id).map(linkTypeMapper::toResponse).orElse(null))
                .filter(Objects::nonNull)
                .toList();

        List<ActionTypeResponse> ats = includedActionIds.stream()
                .map(id -> actionTypeRepository.findById(id).map(actionTypeMapper::toResponse).orElse(null))
                .filter(Objects::nonNull)
                .toList();

        return new GraphResponse(ots, lts, ats);
    }

    @Override
    public OntologyExport exportOntology(String ontologyId) {
        var export = new OntologyExport();
        export.setProperties(propertyRepository.findByOntologyId(ontologyId).stream()
                .map(p -> new CreatePropertyRequest(p.getId(), p.getName(), p.getDataType(), p.getValidationRules()))
                .toList());
        export.setInterfaces(interfaceRepository.findByOntologyId(ontologyId).stream()
                .map(i -> new CreateInterfaceRequest(i.getId(), i.getName(), i.getDescription(),
                        i.getParentInterfaceId(), i.getRequiredPropertyIds()))
                .toList());
        export.setObjectTypes(objectTypeRepository.findByOntologyId(ontologyId).stream()
                .map(ot -> new CreateObjectTypeRequest(ot.getId(), ot.getDisplayName(), ot.getDescription(),
                        ot.getIcon(), ot.getIconColor(), ot.getPropertyBindings(), ot.getImplementedInterfaceIds(),
                        ot.getPrimaryKey(), ot.getTitleKey(), ot.getProjectPath(), ot.getNamespace(), ot.getTags()))
                .toList());
        export.setLinkTypes(linkTypeRepository.findByOntologyId(ontologyId).stream()
                .map(lt -> new CreateLinkTypeRequest(lt.getId(), lt.getName(), lt.getSourceObjectTypeId(),
                        lt.getTargetObjectTypeId(), lt.getCardinality(), lt.getReverseName(),
                        lt.isBidirectional(), lt.getSemantic(), lt.getPropertyBindings()))
                .toList());
        export.setActionTypes(actionTypeRepository.findByOntologyId(ontologyId).stream()
                .map(at -> new CreateActionTypeRequest(at.getId(), at.getName(), at.getDescription(),
                        at.getTargetType(), at.getTargetId(), at.getParameters(),
                        at.getPrecondition(), at.getEffect(), at.getRequiredRoles()))
                .toList());
        return export;
    }

    @Override
    @Transactional
    public void importOntology(String ontologyId, OntologyExport data, String strategy) {
        if (data == null) throw new IllegalArgumentException("Import data must not be null");
        String strat = strategy != null ? strategy.toLowerCase() : "merge";
        if (!strat.equals("merge") && !strat.equals("replace")) {
            throw new IllegalArgumentException("Strategy must be 'merge' or 'replace'");
        }

        if ("replace".equals(strat)) {
            actionTypeRepository.deleteAll(actionTypeRepository.findByOntologyId(ontologyId));
            linkTypeRepository.deleteAll(linkTypeRepository.findByOntologyId(ontologyId));
            objectTypeRepository.deleteAll(objectTypeRepository.findByOntologyId(ontologyId));
            interfaceRepository.deleteAll(interfaceRepository.findByOntologyId(ontologyId));
            propertyRepository.deleteAll(propertyRepository.findByOntologyId(ontologyId));
        }

        // Import in dependency order
        importProperties(ontologyId, data.getProperties(), strat);
        importInterfaces(ontologyId, data.getInterfaces(), strat);
        importObjectTypes(ontologyId, data.getObjectTypes(), strat);
        importLinkTypes(ontologyId, data.getLinkTypes(), strat);
        importActionTypes(ontologyId, data.getActionTypes(), strat);
    }

    private void importProperties(String ontologyId, List<CreatePropertyRequest> list, String strat) {
        if (list == null) return;
        for (var req : list) {
            if ("merge".equals(strat) && propertyRepository.existsById(req.id())) continue;
            propertyService.createProperty(ontologyId, req);
        }
    }

    private void importInterfaces(String ontologyId, List<CreateInterfaceRequest> list, String strat) {
        if (list == null) return;
        for (var req : list) {
            if ("merge".equals(strat) && interfaceRepository.existsById(req.id())) continue;
            interfaceService.createInterface(ontologyId, req);
        }
    }

    private void importObjectTypes(String ontologyId, List<CreateObjectTypeRequest> list, String strat) {
        if (list == null) return;
        for (var req : list) {
            if ("merge".equals(strat) && objectTypeRepository.existsById(req.id())) continue;
            objectTypeService.createObjectType(ontologyId, req);
        }
    }

    private void importLinkTypes(String ontologyId, List<CreateLinkTypeRequest> list, String strat) {
        if (list == null) return;
        for (var req : list) {
            if ("merge".equals(strat) && linkTypeRepository.existsById(req.id())) continue;
            linkTypeService.createLinkType(ontologyId, req);
        }
    }

    private void importActionTypes(String ontologyId, List<CreateActionTypeRequest> list, String strat) {
        if (list == null) return;
        for (var req : list) {
            if ("merge".equals(strat) && actionTypeRepository.existsById(req.id())) continue;
            actionTypeService.createActionType(ontologyId, req);
        }
    }

    // ---- private helpers ----

    private List<ObjectType> fetchObjectTypes(String ontologyId, String namespace, String tags) {
        if (namespace != null && !namespace.isBlank()) {
            return objectTypeRepository.findByOntologyIdAndNamespace(ontologyId, namespace,
                    PageRequest.of(0, Integer.MAX_VALUE, Sort.by("id"))).getContent();
        }
        if (tags != null && !tags.isBlank()) {
            String tagArray = Arrays.stream(tags.split(","))
                    .map(String::trim)
                    .map(t -> "\"" + t + "\"")
                    .collect(Collectors.joining(",", "[", "]"));
            return objectTypeRepository.findByOntologyIdAndTagsContaining(ontologyId, tagArray,
                    PageRequest.of(0, Integer.MAX_VALUE, Sort.by("id"))).getContent();
        }
        return objectTypeRepository.findByOntologyId(ontologyId);
    }

    private org.springframework.data.domain.Page<ObjectType> fetchObjectTypesPage(
            String ontologyId, String namespace, List<String> tagList,
            org.springframework.data.domain.Pageable pageable) {
        if (namespace != null && !namespace.isBlank()) {
            return objectTypeRepository.findByOntologyIdAndNamespace(ontologyId, namespace, pageable);
        }
        if (tagList != null && !tagList.isEmpty()) {
            String tagArray = tagList.stream()
                    .map(t -> "\"" + t + "\"")
                    .collect(Collectors.joining(",", "[", "]"));
            return objectTypeRepository.findByOntologyIdAndTagsContaining(ontologyId, tagArray, pageable);
        }
        return objectTypeRepository.findByOntologyId(ontologyId, pageable);
    }

    private boolean matches(String field, String keyword) {
        return field != null && field.toLowerCase().contains(keyword);
    }

    private OntologyResponse toOntologyResponse(Ontology ontology) {
        return new OntologyResponse(ontology.getId(), ontology.getName(), ontology.getDescription(),
                ontology.getCreatedAt(), ontology.getUpdatedAt());
    }
}
