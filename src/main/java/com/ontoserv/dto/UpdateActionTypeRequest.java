package com.ontoserv.dto;

import com.ontoserv.enums.TargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record UpdateActionTypeRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1024) String description,
        TargetType targetType,
        String targetId,
        List<ActionParameter> parameters,
        Map<String, Object> precondition,
        Map<String, Object> effect,
        List<String> requiredRoles
) {}
