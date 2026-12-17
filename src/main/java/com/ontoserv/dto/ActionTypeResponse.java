package com.ontoserv.dto;

import com.ontoserv.enums.TargetType;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ActionTypeResponse(
        String id,
        String name,
        String description,
        TargetType targetType,
        String targetId,
        List<ActionParameter> parameters,
        Map<String, Object> precondition,
        Map<String, Object> effect,
        List<String> requiredRoles,
        Instant createdAt,
        Instant updatedAt
) {}
