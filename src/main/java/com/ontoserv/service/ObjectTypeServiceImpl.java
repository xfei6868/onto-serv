package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.ActionType;
import com.ontoserv.entity.LinkType;
import com.ontoserv.entity.ObjectType;
import com.ontoserv.enums.TargetType;
import com.ontoserv.exception.DuplicateObjectTypeException;
import com.ontoserv.exception.ObjectTypeNotFoundException;
import com.ontoserv.exception.ObjectTypeReferencedException;
import com.ontoserv.exception.OntologyNotFoundException;
import com.ontoserv.mapper.ActionTypeMapper;
import com.ontoserv.mapper.LinkTypeMapper;
import com.ontoserv.mapper.ObjectTypeMapper;
import com.ontoserv.repository.ActionTypeRepository;
import com.ontoserv.repository.LinkTypeRepository;
import com.ontoserv.repository.ObjectTypeRepository;
import com.ontoserv.repository.OntologyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ObjectTypeServiceImpl implements ObjectTypeService {

    private final ObjectTypeRepository repository;
    private final LinkTypeRepository linkTypeRepository;
    private final ActionTypeRepository actionTypeRepository;
    private final OntologyRepository ontologyRepository;
    private final PropertyService propertyService;
    private final InterfaceService interfaceService;
    private final ObjectTypeMapper mapper;
    private final LinkTypeMapper linkTypeMapper;
    private final ActionTypeMapper actionTypeMapper;

    public ObjectTypeServiceImpl(ObjectTypeRepository repository, LinkTypeRepository linkTypeRepository,
                                  ActionTypeRepository actionTypeRepository, OntologyRepository ontologyRepository,
                                  PropertyService propertyService, InterfaceService interfaceService,
                                  ObjectTypeMapper mapper, LinkTypeMapper linkTypeMapper,
                                  ActionTypeMapper actionTypeMapper) {
        this.repository = repository;
        this.linkTypeRepository = linkTypeRepository;
        this.actionTypeRepository = actionTypeRepository;
        this.ontologyRepository = ontologyRepository;
        this.propertyService = propertyService;
        this.interfaceService = interfaceService;
        this.mapper = mapper;
        this.linkTypeMapper = linkTypeMapper;
        this.actionTypeMapper = actionTypeMapper;
    }

    @Override
    public ObjectTypeResponse createObjectType(String ontologyId, CreateObjectTypeRequest request) {
        if (!ontologyRepository.existsById(ontologyId)) {
            throw new OntologyNotFoundException(ontologyId);
        }
        validateObjectTypeDefinition(
                request.id(),
                request.displayName(),
                request.description(),
                request.propertyBindings(),
                request.primaryKey(),
                request.titleKey(),
                true
        );
        if (repository.existsById(request.id())) {
            throw new DuplicateObjectTypeException(request.id());
        }
        if (repository.existsByOntologyIdAndDisplayName(ontologyId, request.displayName())) {
            throw new IllegalArgumentException("ObjectType Chinese name '" + request.displayName() + "' already exists in ontology '" + ontologyId + "'");
        }
        validatePropertyBindings(ontologyId, request.propertyBindings());
        validateInterfaceContract(ontologyId, request.propertyBindings(), request.implementedInterfaceIds());

        ObjectType entity = mapper.toEntity(request, ontologyId);
        entity = repository.save(entity);

        incrementPropertyRefs(ontologyId, request.propertyBindings());
        incrementInterfaceRefs(ontologyId, request.implementedInterfaceIds());
        return mapper.toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public ObjectTypeResponse getObjectType(String ontologyId, String id) {
        ObjectType entity = repository.findById(id)
                .orElseThrow(() -> new ObjectTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ObjectTypeNotFoundException(id);
        }
        return mapper.toResponse(entity);
    }

    @Override
    public ObjectTypeResponse updateObjectType(String ontologyId, String id, UpdateObjectTypeRequest request) {
        ObjectType entity = repository.findById(id)
                .orElseThrow(() -> new ObjectTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ObjectTypeNotFoundException(id);
        }
        String nextId = request.id() != null && !request.id().isBlank() ? request.id() : id;
        validateObjectTypeDefinition(
                nextId,
                request.displayName(),
                request.description(),
                request.propertyBindings(),
                request.primaryKey(),
                request.titleKey(),
                false
        );
        boolean renaming = !nextId.equals(id);
        if (renaming && repository.existsById(nextId)) {
            throw new DuplicateObjectTypeException(nextId);
        }
        if (repository.findByOntologyIdAndDisplayName(ontologyId, request.displayName()).stream()
                .anyMatch(existing -> !existing.getId().equals(id))) {
            throw new IllegalArgumentException("ObjectType Chinese name '" + request.displayName() + "' already exists in ontology '" + ontologyId + "'");
        }
        validatePropertyBindings(ontologyId, request.propertyBindings());
        validateInterfaceContract(ontologyId, request.propertyBindings(), request.implementedInterfaceIds());

        List<PropertyBinding> oldBindings = entity.getPropertyBindings();
        List<String> oldInterfaceIds = entity.getImplementedInterfaceIds();
        List<PropertyBinding> newBindings = request.propertyBindings() != null
                ? request.propertyBindings() : List.of();
        List<String> newInterfaceIds = request.implementedInterfaceIds() != null
                ? request.implementedInterfaceIds() : List.of();

        if (renaming) {
            updateReferencesForRename(ontologyId, id, nextId);
            ObjectType renamed = new ObjectType();
            renamed.setId(nextId);
            renamed.setOntologyId(ontologyId);
            mapper.updateEntity(renamed, request);
            entity = repository.save(renamed);
            repository.deleteById(id);
        } else {
            mapper.updateEntity(entity, request);
            entity = repository.save(entity);
        }

        syncPropertyRefs(ontologyId, oldBindings, newBindings);
        syncInterfaceRefs(ontologyId, oldInterfaceIds, newInterfaceIds);
        return mapper.toResponse(entity);
    }

    @Override
    public void deleteObjectType(String ontologyId, String id) {
        ObjectType entity = repository.findById(id)
                .orElseThrow(() -> new ObjectTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ObjectTypeNotFoundException(id);
        }

        // cascade delete check — prevent deletion if referenced by LinkType or ActionType
        var unpaged = PageRequest.of(0, Integer.MAX_VALUE);
        List<String> referencingLinks = linkTypeRepository.findByOntologyId(ontologyId, unpaged).getContent().stream()
                .filter(lt -> lt.getSourceObjectTypeId().equals(id) || lt.getTargetObjectTypeId().equals(id))
                .map(LinkType::getId)
                .toList();
        List<String> referencingActions = actionTypeRepository
                .findByOntologyIdAndTargetTypeAndTargetId(ontologyId, TargetType.OBJECT_TYPE, id, unpaged).getContent().stream()
                .map(ActionType::getId)
                .toList();
        if (!referencingLinks.isEmpty() || !referencingActions.isEmpty()) {
            throw new ObjectTypeReferencedException(id, referencingLinks, referencingActions);
        }

        decrementPropertyRefs(ontologyId, entity.getPropertyBindings());
        decrementInterfaceRefs(ontologyId, entity.getImplementedInterfaceIds());
        repository.delete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ObjectTypeResponse> listObjectTypes(String ontologyId, String namespace, List<String> tags,
                                                              int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));

        Page<ObjectType> pageResult;
        if (namespace != null) {
            pageResult = repository.findByOntologyIdAndNamespace(ontologyId, namespace, pageable);
        } else if (tags != null && !tags.isEmpty()) {
            String tagArray = tags.stream()
                    .map(t -> "\"" + t + "\"")
                    .collect(Collectors.joining(",", "[", "]"));
            pageResult = repository.findByOntologyIdAndTagsContaining(ontologyId, tagArray, pageable);
        } else {
            pageResult = repository.findByOntologyId(ontologyId, pageable);
        }

        List<ObjectTypeResponse> content = pageResult.getContent().stream()
                .map(mapper::toResponse)
                .toList();

        return new PagedResponse<>(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterfaceStatusResponse> getInterfacesOfObjectType(String ontologyId, String objectTypeId) {
        ObjectType entity = repository.findById(objectTypeId)
                .orElseThrow(() -> new ObjectTypeNotFoundException(objectTypeId));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ObjectTypeNotFoundException(objectTypeId);
        }

        Set<String> boundPropertyIds = entity.getPropertyBindings() != null
                ? entity.getPropertyBindings().stream()
                    .map(PropertyBinding::propertyId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet())
                : Set.of();

        List<InterfaceStatusResponse> statuses = new ArrayList<>();
        if (entity.getImplementedInterfaceIds() == null) return statuses;

        for (String ifaceId : entity.getImplementedInterfaceIds()) {
            try {
                InterfaceResponse iface = interfaceService.getInterface(ontologyId, ifaceId);
                List<String> required = iface.expandedRequiredPropertyIds();
                List<String> missing = required.stream()
                        .filter(r -> !boundPropertyIds.contains(r))
                        .toList();
                statuses.add(new InterfaceStatusResponse(
                        iface.id(), iface.name(), missing.isEmpty(), missing));
            } catch (Exception e) {
                statuses.add(new InterfaceStatusResponse(
                        ifaceId, "(deleted)", false, List.of("Interface not found")));
            }
        }
        return statuses;
    }

    @Override
    public List<InterfaceStatusResponse> setInterfacesOfObjectType(String ontologyId, String objectTypeId, List<String> interfaceIds) {
        ObjectType entity = repository.findById(objectTypeId)
                .orElseThrow(() -> new ObjectTypeNotFoundException(objectTypeId));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ObjectTypeNotFoundException(objectTypeId);
        }

        List<String> oldIds = entity.getImplementedInterfaceIds() != null
                ? new ArrayList<>(entity.getImplementedInterfaceIds()) : List.of();
        List<String> newIds = interfaceIds != null ? new ArrayList<>(interfaceIds) : List.of();

        validateInterfaceContract(ontologyId, entity.getPropertyBindings(), newIds);

        entity.setImplementedInterfaceIds(newIds);
        repository.save(entity);

        syncInterfaceRefs(ontologyId, oldIds, newIds);
        return getInterfacesOfObjectType(ontologyId, objectTypeId);
    }

    @Override
    @Transactional(readOnly = true)
    public ObjectTypeLinksResponse getObjectTypeLinks(String ontologyId, String id, String direction) {
        ObjectType entity = repository.findById(id)
                .orElseThrow(() -> new ObjectTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ObjectTypeNotFoundException(id);
        }
        var pageable = PageRequest.of(0, Integer.MAX_VALUE, Sort.by(Sort.Direction.ASC, "id"));
        List<LinkTypeResponse> incoming = List.of();
        List<LinkTypeResponse> outgoing = List.of();
        if (direction == null || "incoming".equalsIgnoreCase(direction) || "both".equalsIgnoreCase(direction)) {
            incoming = linkTypeRepository.findByOntologyIdAndTargetObjectTypeId(ontologyId, id, pageable).getContent().stream()
                    .map(linkTypeMapper::toResponse).toList();
        }
        if (direction == null || "outgoing".equalsIgnoreCase(direction) || "both".equalsIgnoreCase(direction)) {
            outgoing = linkTypeRepository.findByOntologyIdAndSourceObjectTypeId(ontologyId, id, pageable).getContent().stream()
                    .map(linkTypeMapper::toResponse).toList();
        }
        return new ObjectTypeLinksResponse(id, incoming, outgoing);
    }

    @Override
    @Transactional(readOnly = true)
    public ObjectTypeActionsResponse getObjectTypeActions(String ontologyId, String id) {
        ObjectType entity = repository.findById(id)
                .orElseThrow(() -> new ObjectTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ObjectTypeNotFoundException(id);
        }
        var pageable = PageRequest.of(0, Integer.MAX_VALUE, Sort.by(Sort.Direction.ASC, "id"));
        List<ActionTypeResponse> actions = actionTypeRepository
                .findByOntologyIdAndTargetTypeAndTargetId(ontologyId, TargetType.OBJECT_TYPE, id, pageable).getContent().stream()
                .map(actionTypeMapper::toResponse).toList();
        return new ObjectTypeActionsResponse(id, actions);
    }

    // ---- private helpers ----

    private void updateReferencesForRename(String ontologyId, String oldId, String newId) {
        var unpaged = PageRequest.of(0, Integer.MAX_VALUE);
        List<LinkType> links = linkTypeRepository.findByOntologyId(ontologyId, unpaged).getContent().stream()
                .filter(lt -> oldId.equals(lt.getSourceObjectTypeId()) || oldId.equals(lt.getTargetObjectTypeId()))
                .toList();
        for (LinkType link : links) {
            if (oldId.equals(link.getSourceObjectTypeId())) {
                link.setSourceObjectTypeId(newId);
            }
            if (oldId.equals(link.getTargetObjectTypeId())) {
                link.setTargetObjectTypeId(newId);
            }
        }
        linkTypeRepository.saveAll(links);

        List<ActionType> actions = actionTypeRepository
                .findByOntologyIdAndTargetTypeAndTargetId(ontologyId, TargetType.OBJECT_TYPE, oldId, unpaged)
                .getContent();
        for (ActionType action : actions) {
            action.setTargetId(newId);
        }
        actionTypeRepository.saveAll(actions);
    }

    private void validateObjectTypeDefinition(String id, String displayName, String description,
                                              List<PropertyBinding> bindings, String primaryKey,
                                              String titleKey, boolean create) {
        if (id == null || !id.matches("^[A-Za-z][A-Za-z0-9_]{0,63}$")) {
            throw new IllegalArgumentException("ObjectType English name must be 1-64 characters, start with a letter, and contain only letters, numbers, or underscores");
        }
        if (displayName == null || displayName.isBlank() || displayName.length() > 254
                || displayName.contains("/") || displayName.contains("\\") || displayName.equals(".")) {
            throw new IllegalArgumentException("ObjectType Chinese name must be 1-254 characters, cannot contain / or \\, and cannot be only '.'");
        }
        if (description != null && (description.length() < 1 || description.length() > 200)) {
            throw new IllegalArgumentException("ObjectType description must be 1-200 characters");
        }

        Set<String> fieldNames = new HashSet<>();
        if (bindings != null) {
            for (PropertyBinding binding : bindings) {
                String fieldName = bindingKey(binding);
                if (fieldName == null) continue;
                if (!fieldName.matches("^[A-Za-z][A-Za-z0-9_]{0,63}$")) {
                    throw new IllegalArgumentException("ObjectType field name must be 1-64 characters, start with a letter, and contain only letters, numbers, or underscores");
                }
                if (!fieldNames.add(fieldName)) {
                    throw new IllegalArgumentException("ObjectType field name '" + fieldName + "' must be unique within the ObjectType");
                }
                if (binding.description() != null && (binding.description().length() > 254
                        || binding.description().contains("/") || binding.description().contains("\\"))) {
                    throw new IllegalArgumentException("ObjectType field description must be 1-254 characters and cannot contain / or \\");
                }
                if (create && Boolean.TRUE.equals(binding.overrideRequired()) && !Objects.equals(fieldName, primaryKey)) {
                    throw new IllegalArgumentException("New fields cannot be non-null unless they are the primary key");
                }
            }
        }

        if (primaryKey != null && !primaryKey.isBlank() && !fieldNames.contains(primaryKey)) {
            throw new IllegalArgumentException("ObjectType primaryKey must reference an existing field");
        }
        if (titleKey != null && !titleKey.isBlank() && !fieldNames.contains(titleKey)) {
            throw new IllegalArgumentException("ObjectType titleKey must reference an existing field");
        }
    }

    private void validatePropertyBindings(String ontologyId, List<PropertyBinding> bindings) {
        if (bindings == null || bindings.isEmpty()) return;
        for (PropertyBinding binding : bindings) {
            if (isSharedBinding(binding)) {
                PropertyResponse property;
                try {
                    property = propertyService.getProperty(ontologyId, binding.propertyId());
                } catch (Exception e) {
                    throw new IllegalArgumentException(
                            "Shared property '" + binding.propertyId() + "' does not exist");
                }
                if (Boolean.TRUE.equals(binding.fullTextSearch()) && property.dataType() != com.ontoserv.enums.DataType.STRING) {
                    throw new IllegalArgumentException("fullTextSearch can only be enabled for String properties");
                }
            } else {
                validateLocalBinding(binding);
            }
        }
    }

    private void validateInterfaceContract(String ontologyId, List<PropertyBinding> bindings, List<String> interfaceIds) {
        if (interfaceIds == null || interfaceIds.isEmpty()) return;

        Set<String> boundPropertyIds = bindings != null
                ? bindings.stream()
                    .map(PropertyBinding::propertyId)
                    .filter(this::hasSharedPropertyId)
                    .collect(Collectors.toSet())
                : Set.of();

        for (String ifaceId : interfaceIds) {
            List<String> required = interfaceService.getExpandedRequiredPropertyIds(ontologyId, ifaceId);
            List<String> missing = required.stream()
                    .filter(r -> !boundPropertyIds.contains(r))
                    .toList();
            if (!missing.isEmpty()) {
                throw new IllegalArgumentException(
                        "Interface '" + ifaceId + "' requires properties that are not bound: " + missing);
            }
        }
    }

    private void incrementPropertyRefs(String ontologyId, List<PropertyBinding> bindings) {
        if (bindings == null) return;
        for (PropertyBinding binding : bindings) {
            if (isSharedBinding(binding)) propertyService.incrementRefCount(ontologyId, binding.propertyId());
        }
    }

    private void decrementPropertyRefs(String ontologyId, List<PropertyBinding> bindings) {
        if (bindings == null) return;
        for (PropertyBinding binding : bindings) {
            if (isSharedBinding(binding)) propertyService.decrementRefCount(ontologyId, binding.propertyId());
        }
    }

    private void syncPropertyRefs(String ontologyId, List<PropertyBinding> oldBindings, List<PropertyBinding> newBindings) {
        Set<String> oldIds = oldBindings != null
                ? oldBindings.stream().map(PropertyBinding::propertyId).filter(this::hasSharedPropertyId).collect(Collectors.toSet())
                : Set.of();
        Set<String> newIds = newBindings != null
                ? newBindings.stream().map(PropertyBinding::propertyId).filter(this::hasSharedPropertyId).collect(Collectors.toSet())
                : Set.of();

        for (String id : oldIds) {
            if (!newIds.contains(id)) propertyService.decrementRefCount(ontologyId, id);
        }
        for (String id : newIds) {
            if (!oldIds.contains(id)) propertyService.incrementRefCount(ontologyId, id);
        }
    }

    private boolean isSharedBinding(PropertyBinding binding) {
        return hasSharedPropertyId(binding.propertyId());
    }

    private boolean hasSharedPropertyId(String propertyId) {
        return propertyId != null && !propertyId.isBlank();
    }

    private void validateLocalBinding(PropertyBinding binding) {
        if (binding.localId() == null || binding.localId().isBlank()) {
            throw new IllegalArgumentException("local property localId is required when propertyId is not set");
        }
        if (binding.name() == null || binding.name().isBlank()) {
            throw new IllegalArgumentException("local property name is required when propertyId is not set");
        }
        if (binding.dataType() == null) {
            throw new IllegalArgumentException("local property dataType is required when propertyId is not set");
        }
        if (binding.fullTextSearch() != null && binding.fullTextSearch() && binding.dataType() != com.ontoserv.enums.DataType.STRING) {
            throw new IllegalArgumentException("fullTextSearch can only be enabled for String local fields");
        }
    }

    private String bindingKey(PropertyBinding binding) {
        if (isSharedBinding(binding)) return binding.propertyId();
        return binding.localId();
    }

    private void incrementInterfaceRefs(String ontologyId, List<String> interfaceIds) {
        if (interfaceIds == null) return;
        for (String id : interfaceIds) interfaceService.incrementRefCount(ontologyId, id);
    }

    private void decrementInterfaceRefs(String ontologyId, List<String> interfaceIds) {
        if (interfaceIds == null) return;
        for (String id : interfaceIds) interfaceService.decrementRefCount(ontologyId, id);
    }

    private void syncInterfaceRefs(String ontologyId, List<String> oldIds, List<String> newIds) {
        Set<String> old = oldIds != null ? new HashSet<>(oldIds) : Set.of();
        Set<String> newSet = newIds != null ? new HashSet<>(newIds) : Set.of();
        for (String id : old) {
            if (!newSet.contains(id)) interfaceService.decrementRefCount(ontologyId, id);
        }
        for (String id : newSet) {
            if (!old.contains(id)) interfaceService.incrementRefCount(ontologyId, id);
        }
    }
}
