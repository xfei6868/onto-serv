package com.ontoserv.mapper;

import com.ontoserv.dto.CreateObjectTypeRequest;
import com.ontoserv.dto.ObjectTypeResponse;
import com.ontoserv.dto.UpdateObjectTypeRequest;
import com.ontoserv.entity.ObjectType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class ObjectTypeMapper {

    public ObjectType toEntity(CreateObjectTypeRequest request, String ontologyId) {
        var entity = new ObjectType();
        entity.setId(request.id());
        entity.setDisplayName(request.displayName());
        entity.setDescription(request.description());
        entity.setIcon(request.icon());
        entity.setIconColor(request.iconColor());
        entity.setPropertyBindings(request.propertyBindings());
        entity.setImplementedInterfaceIds(request.implementedInterfaceIds());
        entity.setPrimaryKey(request.primaryKey());
        entity.setTitleKey(request.titleKey());
        entity.setProjectPath(request.projectPath());
        entity.setNamespace(request.namespace());
        entity.setTags(request.tags());
        entity.setOntologyId(ontologyId);
        return entity;
    }

    public void updateEntity(ObjectType entity, UpdateObjectTypeRequest request) {
        if (request.id() != null && !request.id().isBlank()) entity.setId(request.id());
        entity.setDisplayName(request.displayName());
        entity.setDescription(request.description());
        entity.setIcon(request.icon());
        entity.setIconColor(request.iconColor());
        entity.setPropertyBindings(request.propertyBindings());
        entity.setImplementedInterfaceIds(request.implementedInterfaceIds());
        entity.setPrimaryKey(request.primaryKey());
        entity.setTitleKey(request.titleKey());
        entity.setProjectPath(request.projectPath());
        entity.setNamespace(request.namespace());
        entity.setTags(request.tags());
    }

    public ObjectTypeResponse toResponse(ObjectType entity) {
        return new ObjectTypeResponse(
                entity.getId(),
                entity.getDisplayName(),
                entity.getDescription(),
                entity.getIcon(),
                entity.getIconColor(),
                entity.getPropertyBindings() != null ? new ArrayList<>(entity.getPropertyBindings()) : new ArrayList<>(),
                entity.getImplementedInterfaceIds() != null ? new ArrayList<>(entity.getImplementedInterfaceIds()) : new ArrayList<>(),
                entity.getPrimaryKey(),
                entity.getTitleKey(),
                entity.getProjectPath(),
                entity.getNamespace(),
                entity.getTags() != null ? new ArrayList<>(entity.getTags()) : new ArrayList<>(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
