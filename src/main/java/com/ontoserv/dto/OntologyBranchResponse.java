package com.ontoserv.dto;

import java.time.Instant;

public record OntologyBranchResponse(
        String id,
        String ontologyId,
        String displayName,
        String description,
        String baseBranchId,
        boolean master,
        Instant createdAt,
        Instant updatedAt
) {}
