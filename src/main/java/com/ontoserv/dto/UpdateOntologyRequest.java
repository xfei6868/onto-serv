package com.ontoserv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateOntologyRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        String description
) {}
