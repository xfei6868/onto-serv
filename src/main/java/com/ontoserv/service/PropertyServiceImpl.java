package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.Property;
import com.ontoserv.enums.DataType;
import com.ontoserv.exception.DuplicatePropertyException;
import com.ontoserv.exception.OntologyNotFoundException;
import com.ontoserv.exception.PropertyNotFoundException;
import com.ontoserv.exception.PropertyReferencedException;
import com.ontoserv.mapper.PropertyMapper;
import com.ontoserv.repository.ActionTypeRepository;
import com.ontoserv.repository.LinkTypeRepository;
import com.ontoserv.repository.ObjectTypeRepository;
import com.ontoserv.repository.OntologyRepository;
import com.ontoserv.repository.PropertyRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class PropertyServiceImpl implements PropertyService {

    private final PropertyRepository repository;
    private final ObjectTypeRepository objectTypeRepository;
    private final LinkTypeRepository linkTypeRepository;
    private final ActionTypeRepository actionTypeRepository;
    private final OntologyRepository ontologyRepository;
    private final PropertyMapper mapper;

    public PropertyServiceImpl(PropertyRepository repository, ObjectTypeRepository objectTypeRepository,
                                LinkTypeRepository linkTypeRepository, ActionTypeRepository actionTypeRepository,
                                OntologyRepository ontologyRepository, PropertyMapper mapper) {
        this.repository = repository;
        this.objectTypeRepository = objectTypeRepository;
        this.linkTypeRepository = linkTypeRepository;
        this.actionTypeRepository = actionTypeRepository;
        this.ontologyRepository = ontologyRepository;
        this.mapper = mapper;
    }

    @Override
    public PropertyResponse createProperty(String ontologyId, CreatePropertyRequest request) {
        if (!ontologyRepository.existsById(ontologyId)) {
            throw new OntologyNotFoundException(ontologyId);
        }
        if (repository.existsById(request.id())) {
            throw new DuplicatePropertyException(request.id());
        }
        validateDataTypeRules(request.dataType(), request.validationRules());

        Property entity = mapper.toEntity(request, ontologyId);
        entity = repository.save(entity);
        return mapper.toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PropertyResponse getProperty(String ontologyId, String id) {
        Property entity = repository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new PropertyNotFoundException(id);
        }
        return mapper.toResponse(entity);
    }

    @Override
    public PropertyResponse updateProperty(String ontologyId, String id, UpdatePropertyRequest request) {
        Property entity = repository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new PropertyNotFoundException(id);
        }
        validateDataTypeRules(entity.getDataType(), request.validationRules());
        mapper.updateEntity(entity, request);
        entity = repository.save(entity);
        return mapper.toResponse(entity);
    }

    @Override
    public void deleteProperty(String ontologyId, String id) {
        Property entity = repository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new PropertyNotFoundException(id);
        }
        if (entity.getRefCount() > 0) {
            throw new PropertyReferencedException(id, entity.getRefCount());
        }
        repository.delete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PropertyResponse> listProperties(String ontologyId, DataType dataType, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        var pageResult = (dataType != null)
                ? repository.findByOntologyIdAndDataType(ontologyId, dataType, pageable)
                : repository.findByOntologyId(ontologyId, pageable);

        List<PropertyResponse> content = pageResult.getContent().stream()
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
    public PropertyReferencesResponse getPropertyReferences(String ontologyId, String id) {
        Property entity = repository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new PropertyNotFoundException(id);
        }
        String binding = "[{\"propertyId\":\"" + id + "\"}]";
        List<ReferenceEntry> refs = new ArrayList<>();
        objectTypeRepository.findByOntologyIdAndPropertyBindingsContaining(ontologyId, binding)
                .forEach(ot -> refs.add(new ReferenceEntry("OBJECT_TYPE", ot.getId(), ot.getDisplayName())));
        linkTypeRepository.findByOntologyIdAndPropertyBindingsContaining(ontologyId, binding)
                .forEach(lt -> refs.add(new ReferenceEntry("LINK_TYPE", lt.getId(), lt.getName())));
        actionTypeRepository.findByOntologyIdAndParametersContaining(ontologyId, binding)
                .forEach(at -> refs.add(new ReferenceEntry("ACTION_TYPE", at.getId(), at.getName())));
        return new PropertyReferencesResponse(id, refs);
    }

    @Override
    public void incrementRefCount(String ontologyId, String id) {
        Property entity = repository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new PropertyNotFoundException(id);
        }
        entity.setRefCount(entity.getRefCount() + 1);
        repository.save(entity);
    }

    @Override
    public void decrementRefCount(String ontologyId, String id) {
        Property entity = repository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new PropertyNotFoundException(id);
        }
        int newCount = Math.max(0, entity.getRefCount() - 1);
        entity.setRefCount(newCount);
        repository.save(entity);
    }

    private void validateDataTypeRules(DataType dataType, Map<String, Object> validationRules) {
        switch (dataType) {
            case STRING -> {
                if (validationRules == null) break;
                if (validationRules.containsKey("regex") && !(validationRules.get("regex") instanceof String)) {
                    throw new IllegalArgumentException("STRING validationRules 'regex' must be a string");
                }
                if (validationRules.containsKey("minLength")) {
                    Object v = validationRules.get("minLength");
                    if (!(v instanceof Number)) throw new IllegalArgumentException("STRING 'minLength' must be a number");
                }
                if (validationRules.containsKey("maxLength")) {
                    Object v = validationRules.get("maxLength");
                    if (!(v instanceof Number)) throw new IllegalArgumentException("STRING 'maxLength' must be a number");
                }
            }
            case INT -> {
                if (validationRules == null) break;
                if (validationRules.containsKey("min") && !(validationRules.get("min") instanceof Number)) {
                    throw new IllegalArgumentException("INT 'min' must be a number");
                }
                if (validationRules.containsKey("max") && !(validationRules.get("max") instanceof Number)) {
                    throw new IllegalArgumentException("INT 'max' must be a number");
                }
            }
            case DATE -> {
                if (validationRules == null) break;
                if (validationRules.containsKey("format") && !(validationRules.get("format") instanceof String)) {
                    throw new IllegalArgumentException("DATE 'format' must be a string");
                }
            }
            case ENUM -> {
                if (validationRules == null || !validationRules.containsKey("values")) {
                    throw new IllegalArgumentException("ENUM data_type requires 'values' in validationRules");
                }
                Object values = validationRules.get("values");
                if (!(values instanceof List<?> list) || list.isEmpty()) {
                    throw new IllegalArgumentException("ENUM validationRules 'values' must be a non-empty list");
                }
            }
            case ARRAY -> {
                if (validationRules == null || !validationRules.containsKey("itemType")) {
                    throw new IllegalArgumentException("ARRAY data_type requires 'itemType' in validationRules");
                }
                Object itemType = validationRules.get("itemType");
                if (!(itemType instanceof String typeStr)) {
                    throw new IllegalArgumentException("ARRAY validationRules 'itemType' must be a string");
                }
                try {
                    DataType.valueOf(typeStr);
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("ARRAY itemType '" + typeStr + "' is not a valid DataType");
                }
                if (validationRules.containsKey("minItems") && !(validationRules.get("minItems") instanceof Number)) {
                    throw new IllegalArgumentException("ARRAY 'minItems' must be a number");
                }
                if (validationRules.containsKey("maxItems") && !(validationRules.get("maxItems") instanceof Number)) {
                    throw new IllegalArgumentException("ARRAY 'maxItems' must be a number");
                }
            }
            // STRUCT accepts any validationRules (or none)
        }
    }
}
