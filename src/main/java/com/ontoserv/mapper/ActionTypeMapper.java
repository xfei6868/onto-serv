package com.ontoserv.mapper;

import com.ontoserv.dto.ActionTypeResponse;
import com.ontoserv.dto.CreateActionTypeRequest;
import com.ontoserv.dto.UpdateActionTypeRequest;
import com.ontoserv.entity.ActionType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class ActionTypeMapper {

    public ActionType toEntity(CreateActionTypeRequest req, String ontologyId) {
        var entity = new ActionType();
        entity.setId(req.id());
        entity.setName(req.name());
        entity.setDescription(req.description());
        entity.setTargetType(req.targetType());
        entity.setTargetId(req.targetId());
        entity.setParameters(req.parameters());
        entity.setPrecondition(req.precondition());
        entity.setEffect(req.effect());
        entity.setRequiredRoles(req.requiredRoles());
        entity.setOntologyId(ontologyId);
        return entity;
    }

    public void updateEntity(ActionType entity, UpdateActionTypeRequest req) {
        entity.setName(req.name());
        entity.setDescription(req.description());
        if (req.targetType() != null) entity.setTargetType(req.targetType());
        if (req.targetId() != null) entity.setTargetId(req.targetId());
        entity.setParameters(req.parameters());
        entity.setPrecondition(req.precondition());
        entity.setEffect(req.effect());
        entity.setRequiredRoles(req.requiredRoles());
    }

    public ActionTypeResponse toResponse(ActionType entity) {
        return new ActionTypeResponse(
                entity.getId(), entity.getName(), entity.getDescription(),
                entity.getTargetType(), entity.getTargetId(),
                entity.getParameters() != null ? new ArrayList<>(entity.getParameters()) : new ArrayList<>(),
                entity.getPrecondition(), entity.getEffect(),
                entity.getRequiredRoles() != null ? new ArrayList<>(entity.getRequiredRoles()) : new ArrayList<>(),
                entity.getCreatedAt(), entity.getUpdatedAt()
        );
    }
}
