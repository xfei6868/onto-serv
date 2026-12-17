package com.ontoserv.dto;

import com.ontoserv.enums.Cardinality;
import com.ontoserv.enums.Semantic;

import java.time.Instant;
import java.util.List;

public record LinkTypeResponse(
        String id,
        String name,
        String sourceObjectTypeId,
        String targetObjectTypeId,
        Cardinality cardinality,
        String reverseName,
        boolean bidirectional,
        Semantic semantic,
        List<PropertyBinding> propertyBindings,
        Instant createdAt,
        Instant updatedAt
) {}
