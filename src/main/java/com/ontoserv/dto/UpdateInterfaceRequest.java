package com.ontoserv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateInterfaceRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        String description,

        String parentInterfaceId,

        List<String> requiredPropertyIds
) {}
