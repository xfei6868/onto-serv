package com.ontoserv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOntologyBranchRequest(
        @NotBlank(message = "id is required")
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_\\-]{0,63}$",
                message = "Branch id must be 1-64 characters, start with a letter, and contain only letters, numbers, underscores, or hyphens")
        String id,

        @NotBlank(message = "displayName is required")
        @Size(max = 255)
        String displayName,

        String description,
        String baseBranchId
) {}
