package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.InterfaceDef;
import com.ontoserv.entity.ObjectType;
import com.ontoserv.exception.DuplicateInterfaceException;
import com.ontoserv.exception.InterfaceNotFoundException;
import com.ontoserv.exception.InterfaceReferencedException;
import com.ontoserv.exception.OntologyNotFoundException;
import com.ontoserv.mapper.InterfaceMapper;
import com.ontoserv.repository.InterfaceRepository;
import com.ontoserv.repository.ObjectTypeRepository;
import com.ontoserv.repository.OntologyRepository;
import com.ontoserv.repository.PropertyRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class InterfaceServiceImpl implements InterfaceService {

    private final InterfaceRepository repository;
    private final PropertyRepository propertyRepository;
    private final ObjectTypeRepository objectTypeRepository;
    private final OntologyRepository ontologyRepository;
    private final InterfaceMapper mapper;

    public InterfaceServiceImpl(InterfaceRepository repository, PropertyRepository propertyRepository,
                                 ObjectTypeRepository objectTypeRepository, OntologyRepository ontologyRepository,
                                 InterfaceMapper mapper) {
        this.repository = repository;
        this.propertyRepository = propertyRepository;
        this.objectTypeRepository = objectTypeRepository;
        this.ontologyRepository = ontologyRepository;
        this.mapper = mapper;
    }

    @Override
    public InterfaceResponse createInterface(String ontologyId, CreateInterfaceRequest request) {
        if (!ontologyRepository.existsById(ontologyId)) {
            throw new OntologyNotFoundException(ontologyId);
        }
        if (repository.existsById(request.id())) {
            throw new DuplicateInterfaceException(request.id());
        }
        validatePropertyIds(ontologyId, request.requiredPropertyIds());
        validateParentExists(ontologyId, request.parentInterfaceId());
        validateNoCircularInheritance(ontologyId, request.id(), request.parentInterfaceId());

        InterfaceDef entity = mapper.toEntity(request, ontologyId);
        entity = repository.save(entity);
        List<String> expandedIds = expandInheritedPropertyIds(entity);
        return mapper.toResponse(entity, expandedIds);
    }

    @Override
    @Transactional(readOnly = true)
    public InterfaceResponse getInterface(String ontologyId, String id) {
        InterfaceDef entity = repository.findById(id)
                .orElseThrow(() -> new InterfaceNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new InterfaceNotFoundException(id);
        }
        List<String> expandedIds = expandInheritedPropertyIds(entity);
        return mapper.toResponse(entity, expandedIds);
    }

    @Override
    public InterfaceResponse updateInterface(String ontologyId, String id, UpdateInterfaceRequest request) {
        InterfaceDef entity = repository.findById(id)
                .orElseThrow(() -> new InterfaceNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new InterfaceNotFoundException(id);
        }
        validatePropertyIds(ontologyId, request.requiredPropertyIds());
        validateParentExists(ontologyId, request.parentInterfaceId());
        validateNoCircularInheritance(ontologyId, id, request.parentInterfaceId());

        mapper.updateEntity(entity, request);
        entity = repository.save(entity);
        List<String> expandedIds = expandInheritedPropertyIds(entity);
        return mapper.toResponse(entity, expandedIds);
    }

    @Override
    public void deleteInterface(String ontologyId, String id) {
        InterfaceDef entity = repository.findById(id)
                .orElseThrow(() -> new InterfaceNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new InterfaceNotFoundException(id);
        }
        if (entity.getRefCount() > 0) {
            throw new InterfaceReferencedException(id, entity.getRefCount());
        }
        repository.delete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InterfaceResponse> listInterfaces(String ontologyId, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        var pageResult = repository.findByOntologyId(ontologyId, pageable);

        List<InterfaceResponse> content = pageResult.getContent().stream()
                .map(entity -> {
                    List<String> expandedIds = expandInheritedPropertyIds(entity);
                    return mapper.toResponse(entity, expandedIds);
                })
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
    public void incrementRefCount(String ontologyId, String id) {
        InterfaceDef entity = repository.findById(id)
                .orElseThrow(() -> new InterfaceNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new InterfaceNotFoundException(id);
        }
        entity.setRefCount(entity.getRefCount() + 1);
        repository.save(entity);
    }

    @Override
    public void decrementRefCount(String ontologyId, String id) {
        InterfaceDef entity = repository.findById(id)
                .orElseThrow(() -> new InterfaceNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new InterfaceNotFoundException(id);
        }
        entity.setRefCount(Math.max(0, entity.getRefCount() - 1));
        repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getExpandedRequiredPropertyIds(String ontologyId, String interfaceId) {
        InterfaceDef entity = repository.findById(interfaceId)
                .orElseThrow(() -> new InterfaceNotFoundException(interfaceId));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new InterfaceNotFoundException(interfaceId);
        }
        return expandInheritedPropertyIds(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public InterfaceImplementationsResponse getInterfaceImplementations(String ontologyId, String id) {
        InterfaceDef iface = repository.findById(id)
                .orElseThrow(() -> new InterfaceNotFoundException(id));
        if (!iface.getOntologyId().equals(ontologyId)) {
            throw new InterfaceNotFoundException(id);
        }
        List<String> requiredIds = expandInheritedPropertyIds(iface);

        String idArray = "[\"" + id + "\"]";
        List<ObjectType> implementations = objectTypeRepository.findByOntologyIdAndImplementedInterfaceId(ontologyId, idArray);

        List<InterfaceImplementationEntry> entries = new ArrayList<>();
        for (ObjectType ot : implementations) {
            var boundIds = ot.getPropertyBindings() != null
                    ? ot.getPropertyBindings().stream()
                        .map(com.ontoserv.dto.PropertyBinding::propertyId)
                        .filter(propertyId -> propertyId != null && !propertyId.isBlank())
                        .collect(java.util.stream.Collectors.toSet())
                    : java.util.Set.of();
            List<String> missing = requiredIds.stream()
                    .filter(r -> !boundIds.contains(r))
                    .toList();
            entries.add(new InterfaceImplementationEntry(
                    ot.getId(), ot.getDisplayName(), missing.isEmpty(), missing));
        }
        return new InterfaceImplementationsResponse(iface.getId(), iface.getName(), entries);
    }

    // ---- private helpers ----

    private void validatePropertyIds(String ontologyId, List<String> propertyIds) {
        if (propertyIds == null || propertyIds.isEmpty()) return;
        for (String propertyId : propertyIds) {
            if (!propertyRepository.existsById(propertyId)) {
                throw new IllegalArgumentException(
                        "Property '" + propertyId + "' referenced in requiredPropertyIds does not exist");
            }
            propertyRepository.findById(propertyId).ifPresent(p -> {
                if (!p.getOntologyId().equals(ontologyId)) {
                    throw new IllegalArgumentException(
                            "Property '" + propertyId + "' does not belong to ontology '" + ontologyId + "'");
                }
            });
        }
    }

    private void validateParentExists(String ontologyId, String parentInterfaceId) {
        if (parentInterfaceId == null) return;
        if (!repository.existsById(parentInterfaceId)) {
            throw new IllegalArgumentException(
                    "Parent interface '" + parentInterfaceId + "' does not exist");
        }
        repository.findById(parentInterfaceId).ifPresent(p -> {
            if (!p.getOntologyId().equals(ontologyId)) {
                throw new IllegalArgumentException(
                        "Parent interface '" + parentInterfaceId + "' does not belong to ontology '" + ontologyId + "'");
            }
        });
    }

    private void validateNoCircularInheritance(String ontologyId, String selfId, String parentInterfaceId) {
        if (parentInterfaceId == null) return;
        if (parentInterfaceId.equals(selfId)) {
            throw new IllegalArgumentException("An interface cannot inherit from itself");
        }
        // Walk up the parent chain
        Set<String> visited = new LinkedHashSet<>();
        visited.add(selfId);
        String current = parentInterfaceId;
        int maxDepth = 20;
        int depth = 0;
        while (current != null && depth < maxDepth) {
            if (visited.contains(current)) {
                throw new IllegalArgumentException(
                        "Circular inheritance detected: interface '" + current + "' appears twice in the chain");
            }
            visited.add(current);
            InterfaceDef parent = repository.findById(current).orElse(null);
            if (parent == null) break;
            if (!parent.getOntologyId().equals(ontologyId)) {
                throw new IllegalArgumentException(
                        "Parent interface '" + current + "' does not belong to ontology '" + ontologyId + "'");
            }
            current = parent.getParentInterfaceId();
            depth++;
        }
    }

    private List<String> expandInheritedPropertyIds(InterfaceDef entity) {
        Set<String> allIds = new LinkedHashSet<>();
        // Own property IDs first
        if (entity.getRequiredPropertyIds() != null) {
            allIds.addAll(entity.getRequiredPropertyIds());
        }
        // Walk up parent chain
        String parentId = entity.getParentInterfaceId();
        Set<String> visited = new LinkedHashSet<>();
        visited.add(entity.getId());
        int maxDepth = 20;
        int depth = 0;
        while (parentId != null && depth < maxDepth) {
            if (visited.contains(parentId)) break;
            visited.add(parentId);
            InterfaceDef parent = repository.findById(parentId).orElse(null);
            if (parent == null) break;
            if (parent.getRequiredPropertyIds() != null) {
                allIds.addAll(parent.getRequiredPropertyIds());
            }
            parentId = parent.getParentInterfaceId();
            depth++;
        }
        return new ArrayList<>(allIds);
    }
}
