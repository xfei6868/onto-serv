package com.ontoserv.mapper;

import com.ontoserv.dto.CreatePropertyRequest;
import com.ontoserv.dto.PropertyResponse;
import com.ontoserv.dto.UpdatePropertyRequest;
import com.ontoserv.entity.Property;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PropertyMapper {

    public Property toEntity(CreatePropertyRequest request, String ontologyId) {
        var property = new Property();
        property.setId(request.id());
        property.setName(request.name());
        property.setDataType(request.dataType());
        property.setValidationRules(
                request.validationRules() != null ? request.validationRules() : Map.of()
        );
        property.setOntologyId(ontologyId);
        return property;
    }

    public void updateEntity(Property entity, UpdatePropertyRequest request) {
        entity.setName(request.name());
        entity.setValidationRules(
                request.validationRules() != null ? request.validationRules() : Map.of()
        );
    }

    public PropertyResponse toResponse(Property entity) {
        return new PropertyResponse(
                entity.getId(),
                entity.getName(),
                entity.getDataType(),
                entity.getValidationRules(),
                entity.getRefCount(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
