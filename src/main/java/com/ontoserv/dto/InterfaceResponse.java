package com.ontoserv.dto;

import java.time.Instant;
import java.util.List;

public record InterfaceResponse(
        String id,
        String name,
        String description,
        String parentInterfaceId,
        List<String> requiredPropertyIds,
        List<String> expandedRequiredPropertyIds,
        List<PropertyResponse> expandedProperties,
        int refCount,
        Instant createdAt,
        Instant updatedAt
) {}
