package com.ontoserv.dto;

import com.ontoserv.enums.DataType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

public record CreatePropertyRequest(
        @NotBlank(message = "id is required")
        @Pattern(regexp = "^[a-z][a-z0-9._]{0,254}$",
                 message = "id must start with a lowercase letter and contain only letters, digits, dots, and underscores")
        String id,

        @NotBlank(message = "name is required")
        @jakarta.validation.constraints.Size(max = 255)
        String name,

        @NotNull(message = "dataType is required")
        DataType dataType,

        Map<String, Object> validationRules
) {}
