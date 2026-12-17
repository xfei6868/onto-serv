package com.ontoserv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSnapshotRequest(
        @NotBlank @Size(max = 100) String versionLabel,
        String description
) {}
