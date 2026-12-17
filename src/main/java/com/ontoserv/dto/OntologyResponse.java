package com.ontoserv.dto;

import java.time.Instant;

public record OntologyResponse(
        String id,
        String name,
        String description,
        Instant createdAt,
        Instant updatedAt
) {}
