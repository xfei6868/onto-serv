package com.ontoserv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record UpdatePropertyRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        Map<String, Object> validationRules
) {}
