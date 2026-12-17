package com.ontoserv.dto;

import java.time.Instant;
import java.util.List;

public record MergeProposalResponse(
        Long id,
        String ontologyId,
        String sourceBranchId,
        String targetBranchId,
        String status,
        String message,
        List<MergeCheckResult> checks,
        Instant createdAt,
        Instant updatedAt
) {}
