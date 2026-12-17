package com.ontoserv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOntologyRequest(
        @NotBlank(message = "id is required")
        @Pattern(regexp = "^[a-z][a-z0-9._-]{0,254}$",
                message = "id must start with a lowercase letter and contain only letters, digits, dots, underscores, and dashes")
        String id,

        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        String description
) {}
