package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.LinkType;
import com.ontoserv.exception.DuplicateLinkTypeException;
import com.ontoserv.exception.LinkTypeNotFoundException;
import com.ontoserv.exception.OntologyNotFoundException;
import com.ontoserv.mapper.LinkTypeMapper;
import com.ontoserv.repository.LinkTypeRepository;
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
public class LinkTypeServiceImpl implements LinkTypeService {

    private final LinkTypeRepository repository;
    private final OntologyRepository ontologyRepository;
    private final ObjectTypeService objectTypeService;
    private final PropertyService propertyService;
    private final LinkTypeMapper mapper;

    public LinkTypeServiceImpl(LinkTypeRepository repository, OntologyRepository ontologyRepository,
                                ObjectTypeService objectTypeService, PropertyService propertyService,
                                LinkTypeMapper mapper) {
        this.repository = repository;
        this.ontologyRepository = ontologyRepository;
        this.objectTypeService = objectTypeService;
        this.propertyService = propertyService;
        this.mapper = mapper;
    }

    @Override
    public LinkTypeResponse createLinkType(String ontologyId, CreateLinkTypeRequest request) {
        if (!ontologyRepository.existsById(ontologyId)) {
            throw new OntologyNotFoundException(ontologyId);
        }
        if (repository.existsById(request.id())) {
            throw new DuplicateLinkTypeException(request.id());
        }
        validateObjectTypesExist(ontologyId, request.sourceObjectTypeId(), request.targetObjectTypeId());
        validateReverseNameUnique(request.sourceObjectTypeId(), request.targetObjectTypeId(), request.reverseName());
        validatePropertyBindings(ontologyId, request.propertyBindings());

        LinkType entity = mapper.toEntity(request, ontologyId);
        entity = repository.save(entity);
        incrementPropertyRefs(ontologyId, request.propertyBindings());
        return mapper.toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public LinkTypeResponse getLinkType(String ontologyId, String id) {
        LinkType entity = repository.findById(id)
                .orElseThrow(() -> new LinkTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new LinkTypeNotFoundException(id);
        }
        return mapper.toResponse(entity);
    }

    @Override
    public LinkTypeResponse updateLinkType(String ontologyId, String id, UpdateLinkTypeRequest request) {
        LinkType entity = repository.findById(id)
                .orElseThrow(() -> new LinkTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new LinkTypeNotFoundException(id);
        }
        validateReverseNameUnique(entity.getSourceObjectTypeId(), entity.getTargetObjectTypeId(), request.reverseName());
        validatePropertyBindings(ontologyId, request.propertyBindings());

        List<PropertyBinding> oldBindings = entity.getPropertyBindings();
        List<PropertyBinding> newBindings = request.propertyBindings() != null
                ? request.propertyBindings() : List.of();

        mapper.updateEntity(entity, request);
        entity = repository.save(entity);

        syncPropertyRefs(ontologyId, oldBindings, newBindings);
        return mapper.toResponse(entity);
    }

    @Override
    public void deleteLinkType(String ontologyId, String id) {
        LinkType entity = repository.findById(id)
                .orElseThrow(() -> new LinkTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new LinkTypeNotFoundException(id);
        }
        decrementPropertyRefs(ontologyId, entity.getPropertyBindings());
        repository.delete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LinkTypeResponse> listLinkTypes(String ontologyId, String sourceId, String targetId, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));

        Page<LinkType> pageResult;
        if (sourceId != null) {
            pageResult = repository.findByOntologyIdAndSourceObjectTypeId(ontologyId, sourceId, pageable);
        } else if (targetId != null) {
            pageResult = repository.findByOntologyIdAndTargetObjectTypeId(ontologyId, targetId, pageable);
        } else {
            pageResult = repository.findByOntologyId(ontologyId, pageable);
        }

        List<LinkTypeResponse> content = pageResult.getContent().stream()
                .map(mapper::toResponse).toList();

        return new PagedResponse<>(content, pageResult.getNumber(), pageResult.getSize(),
                pageResult.getTotalElements(), pageResult.getTotalPages());
    }

    // ---- private helpers ----

    private void validateObjectTypesExist(String ontologyId, String sourceId, String targetId) {
        if (sourceId.equals(targetId)) {
            throw new IllegalArgumentException("source and target ObjectType cannot be the same");
        }
        try {
            objectTypeService.getObjectType(ontologyId, sourceId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Source ObjectType '" + sourceId + "' does not exist");
        }
        try {
            objectTypeService.getObjectType(ontologyId, targetId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Target ObjectType '" + targetId + "' does not exist");
        }
    }

    private void validateReverseNameUnique(String sourceId, String targetId, String reverseName) {
        if (reverseName == null || reverseName.isBlank()) return;
        if (repository.existsBySourceObjectTypeIdAndTargetObjectTypeIdAndReverseName(
                sourceId, targetId, reverseName)) {
            throw new IllegalArgumentException(
                    "Reverse name '" + reverseName + "' is already used for link between '" + sourceId + "' and '" + targetId + "'");
        }
    }

    private void validatePropertyBindings(String ontologyId, List<PropertyBinding> bindings) {
        if (bindings == null || bindings.isEmpty()) return;
        for (PropertyBinding binding : bindings) {
            if (isSharedBinding(binding)) {
                try {
                    propertyService.getProperty(ontologyId, binding.propertyId());
                } catch (Exception e) {
                    throw new IllegalArgumentException("Shared property '" + binding.propertyId() + "' does not exist");
                }
            } else {
                validateLocalBinding(binding);
            }
        }
    }

    private void incrementPropertyRefs(String ontologyId, List<PropertyBinding> bindings) {
        if (bindings == null) return;
        for (PropertyBinding b : bindings)
            if (isSharedBinding(b)) propertyService.incrementRefCount(ontologyId, b.propertyId());
    }

    private void decrementPropertyRefs(String ontologyId, List<PropertyBinding> bindings) {
        if (bindings == null) return;
        for (PropertyBinding b : bindings)
            if (isSharedBinding(b)) propertyService.decrementRefCount(ontologyId, b.propertyId());
    }

    private void syncPropertyRefs(String ontologyId, List<PropertyBinding> oldBindings, List<PropertyBinding> newBindings) {
        Set<String> oldIds = oldBindings != null
                ? oldBindings.stream().map(PropertyBinding::propertyId).filter(this::hasSharedPropertyId).collect(Collectors.toSet()) : Set.of();
        Set<String> newIds = newBindings != null
                ? newBindings.stream().map(PropertyBinding::propertyId).filter(this::hasSharedPropertyId).collect(Collectors.toSet()) : Set.of();
        for (String pid : oldIds)
            if (!newIds.contains(pid)) propertyService.decrementRefCount(ontologyId, pid);
        for (String pid : newIds)
            if (!oldIds.contains(pid)) propertyService.incrementRefCount(ontologyId, pid);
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
    }
}
