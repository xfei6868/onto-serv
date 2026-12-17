package com.ontoserv.dto;

import java.time.Instant;

public record SnapshotResponse(
        Long id,
        String versionLabel,
        String description,
        Instant createdAt,
        OntologyExport data
) {}
