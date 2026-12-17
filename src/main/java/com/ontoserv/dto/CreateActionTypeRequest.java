package com.ontoserv.dto;

import com.ontoserv.enums.TargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record CreateActionTypeRequest(
        @NotBlank @Pattern(regexp = "^[a-z][a-z0-9._]{0,254}$") String id,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1024) String description,
        @NotNull TargetType targetType,
        @NotBlank String targetId,
        List<ActionParameter> parameters,
        Map<String, Object> precondition,
        Map<String, Object> effect,
        List<String> requiredRoles
) {}
