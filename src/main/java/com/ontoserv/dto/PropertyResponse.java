package com.ontoserv.dto;

import com.ontoserv.enums.DataType;

import java.time.Instant;
import java.util.Map;

public record PropertyResponse(
        String id,
        String name,
        DataType dataType,
        Map<String, Object> validationRules,
        int refCount,
        Instant createdAt,
        Instant updatedAt
) {}
