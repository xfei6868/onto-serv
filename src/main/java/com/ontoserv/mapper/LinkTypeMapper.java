package com.ontoserv.mapper;

import com.ontoserv.dto.CreateLinkTypeRequest;
import com.ontoserv.dto.LinkTypeResponse;
import com.ontoserv.dto.UpdateLinkTypeRequest;
import com.ontoserv.entity.LinkType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class LinkTypeMapper {

    public LinkType toEntity(CreateLinkTypeRequest req, String ontologyId) {
        var entity = new LinkType();
        entity.setId(req.id());
        entity.setName(req.name());
        entity.setSourceObjectTypeId(req.sourceObjectTypeId());
        entity.setTargetObjectTypeId(req.targetObjectTypeId());
        entity.setCardinality(req.cardinality() != null ? req.cardinality() : com.ontoserv.enums.Cardinality.ONE_TO_MANY);
        entity.setReverseName(req.reverseName());
        entity.setBidirectional(req.bidirectional() != null ? req.bidirectional() : true);
        entity.setSemantic(req.semantic() != null ? req.semantic() : com.ontoserv.enums.Semantic.NONE);
        entity.setPropertyBindings(req.propertyBindings());
        entity.setOntologyId(ontologyId);
        return entity;
    }

    public void updateEntity(LinkType entity, UpdateLinkTypeRequest req) {
        entity.setName(req.name());
        if (req.cardinality() != null) entity.setCardinality(req.cardinality());
        entity.setReverseName(req.reverseName());
        if (req.bidirectional() != null) entity.setBidirectional(req.bidirectional());
        if (req.semantic() != null) entity.setSemantic(req.semantic());
        entity.setPropertyBindings(req.propertyBindings());
    }

    public LinkTypeResponse toResponse(LinkType entity) {
        return new LinkTypeResponse(
                entity.getId(), entity.getName(),
                entity.getSourceObjectTypeId(), entity.getTargetObjectTypeId(),
                entity.getCardinality(), entity.getReverseName(),
                entity.isBidirectional(), entity.getSemantic(),
                entity.getPropertyBindings() != null ? new ArrayList<>(entity.getPropertyBindings()) : new ArrayList<>(),
                entity.getCreatedAt(), entity.getUpdatedAt()
        );
    }
}
