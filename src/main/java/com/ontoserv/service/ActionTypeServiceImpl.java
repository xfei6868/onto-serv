package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.ActionType;
import com.ontoserv.enums.TargetType;
import com.ontoserv.exception.ActionTypeNotFoundException;
import com.ontoserv.exception.DuplicateActionTypeException;
import com.ontoserv.exception.OntologyNotFoundException;
import com.ontoserv.mapper.ActionTypeMapper;
import com.ontoserv.repository.ActionTypeRepository;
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
public class ActionTypeServiceImpl implements ActionTypeService {

    private final ActionTypeRepository repository;
    private final OntologyRepository ontologyRepository;
    private final ObjectTypeService objectTypeService;
    private final LinkTypeService linkTypeService;
    private final PropertyService propertyService;
    private final ActionTypeMapper mapper;

    public ActionTypeServiceImpl(ActionTypeRepository repository, OntologyRepository ontologyRepository,
                                  ObjectTypeService objectTypeService, LinkTypeService linkTypeService,
                                  PropertyService propertyService, ActionTypeMapper mapper) {
        this.repository = repository;
        this.ontologyRepository = ontologyRepository;
        this.objectTypeService = objectTypeService;
        this.linkTypeService = linkTypeService;
        this.propertyService = propertyService;
        this.mapper = mapper;
    }

    @Override
    public ActionTypeResponse createActionType(String ontologyId, CreateActionTypeRequest request) {
        if (!ontologyRepository.existsById(ontologyId)) {
            throw new OntologyNotFoundException(ontologyId);
        }
        if (repository.existsById(request.id())) {
            throw new DuplicateActionTypeException(request.id());
        }
        validateTargetExists(ontologyId, request.targetType(), request.targetId());
        validateParameters(ontologyId, request.parameters());

        ActionType entity = mapper.toEntity(request, ontologyId);
        entity = repository.save(entity);
        incrementParameterRefs(ontologyId, request.parameters());
        return mapper.toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public ActionTypeResponse getActionType(String ontologyId, String id) {
        ActionType entity = repository.findById(id)
                .orElseThrow(() -> new ActionTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ActionTypeNotFoundException(id);
        }
        return mapper.toResponse(entity);
    }

    @Override
    public ActionTypeResponse updateActionType(String ontologyId, String id, UpdateActionTypeRequest request) {
        ActionType entity = repository.findById(id)
                .orElseThrow(() -> new ActionTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ActionTypeNotFoundException(id);
        }

        TargetType newTargetType = request.targetType() != null ? request.targetType() : entity.getTargetType();
        String newTargetId = request.targetId() != null ? request.targetId() : entity.getTargetId();
        validateTargetExists(ontologyId, newTargetType, newTargetId);
        validateParameters(ontologyId, request.parameters());

        List<ActionParameter> oldParams = entity.getParameters();
        List<ActionParameter> newParams = request.parameters() != null ? request.parameters() : List.of();

        mapper.updateEntity(entity, request);
        entity = repository.save(entity);

        syncParameterRefs(ontologyId, oldParams, newParams);
        return mapper.toResponse(entity);
    }

    @Override
    public void deleteActionType(String ontologyId, String id) {
        ActionType entity = repository.findById(id)
                .orElseThrow(() -> new ActionTypeNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new ActionTypeNotFoundException(id);
        }
        decrementParameterRefs(ontologyId, entity.getParameters());
        repository.delete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ActionTypeResponse> listActionTypes(String ontologyId, String targetType, String targetId, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));

        Page<ActionType> pageResult;
        if (targetType != null) {
            pageResult = repository.findByOntologyIdAndTargetType(ontologyId, TargetType.valueOf(targetType), pageable);
        } else if (targetId != null) {
            pageResult = repository.findByOntologyIdAndTargetId(ontologyId, targetId, pageable);
        } else {
            pageResult = repository.findByOntologyId(ontologyId, pageable);
        }

        List<ActionTypeResponse> content = pageResult.getContent().stream()
                .map(mapper::toResponse).toList();

        return new PagedResponse<>(content, pageResult.getNumber(), pageResult.getSize(),
                pageResult.getTotalElements(), pageResult.getTotalPages());
    }

    // ---- private helpers ----

    private void validateTargetExists(String ontologyId, TargetType targetType, String targetId) {
        try {
            if (targetType == TargetType.OBJECT_TYPE) {
                objectTypeService.getObjectType(ontologyId, targetId);
            } else {
                linkTypeService.getLinkType(ontologyId, targetId);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Target " + targetType + " '" + targetId + "' does not exist");
        }
    }

    private void validateParameters(String ontologyId, List<ActionParameter> params) {
        if (params == null || params.isEmpty()) return;
        var seen = new HashSet<String>();
        for (ActionParameter p : params) {
            if (p.name() == null || p.name().isBlank()) {
                throw new IllegalArgumentException("parameter.name is required");
            }
            if (p.propertyId() == null || p.propertyId().isBlank()) {
                throw new IllegalArgumentException("parameter.propertyId is required");
            }
            if (!seen.add(p.name())) {
                throw new IllegalArgumentException("Duplicate parameter name '" + p.name() + "'");
            }
            try {
                propertyService.getProperty(ontologyId, p.propertyId());
            } catch (Exception e) {
                throw new IllegalArgumentException("Property '" + p.propertyId() + "' does not exist");
            }
        }
    }

    private void incrementParameterRefs(String ontologyId, List<ActionParameter> params) {
        if (params == null) return;
        for (ActionParameter p : params) propertyService.incrementRefCount(ontologyId, p.propertyId());
    }

    private void decrementParameterRefs(String ontologyId, List<ActionParameter> params) {
        if (params == null) return;
        for (ActionParameter p : params) propertyService.decrementRefCount(ontologyId, p.propertyId());
    }

    private void syncParameterRefs(String ontologyId, List<ActionParameter> oldParams, List<ActionParameter> newParams) {
        Set<String> oldIds = oldParams != null
                ? oldParams.stream().map(ActionParameter::propertyId).collect(Collectors.toSet()) : Set.of();
        Set<String> newIds = newParams != null
                ? newParams.stream().map(ActionParameter::propertyId).collect(Collectors.toSet()) : Set.of();
        for (String pid : oldIds)
            if (!newIds.contains(pid)) propertyService.decrementRefCount(ontologyId, pid);
        for (String pid : newIds)
            if (!oldIds.contains(pid)) propertyService.incrementRefCount(ontologyId, pid);
    }
}
