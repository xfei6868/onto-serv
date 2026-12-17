package com.ontoserv.mapper;

import com.ontoserv.dto.CreateInterfaceRequest;
import com.ontoserv.dto.InterfaceResponse;
import com.ontoserv.dto.UpdateInterfaceRequest;
import com.ontoserv.entity.InterfaceDef;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class InterfaceMapper {

    public InterfaceDef toEntity(CreateInterfaceRequest request, String ontologyId) {
        var entity = new InterfaceDef();
        entity.setId(request.id());
        entity.setName(request.name());
        entity.setDescription(request.description());
        entity.setParentInterfaceId(request.parentInterfaceId());
        entity.setRequiredPropertyIds(
                request.requiredPropertyIds() != null ? new ArrayList<>(request.requiredPropertyIds()) : new ArrayList<>()
        );
        entity.setOntologyId(ontologyId);
        return entity;
    }

    public void updateEntity(InterfaceDef entity, UpdateInterfaceRequest request) {
        entity.setName(request.name());
        entity.setDescription(request.description());
        entity.setParentInterfaceId(request.parentInterfaceId());
        entity.setRequiredPropertyIds(
                request.requiredPropertyIds() != null ? new ArrayList<>(request.requiredPropertyIds()) : new ArrayList<>()
        );
    }

    public InterfaceResponse toResponse(InterfaceDef entity, List<String> expandedIds) {
        return new InterfaceResponse(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.getParentInterfaceId(),
                entity.getRequiredPropertyIds(),
                expandedIds,
                null,
                entity.getRefCount(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
