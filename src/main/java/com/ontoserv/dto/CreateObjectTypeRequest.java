package com.ontoserv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateObjectTypeRequest(
        @NotBlank(message = "id is required")
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{0,63}$",
                message = "English name must be 1-64 characters, start with a letter, and contain only letters, numbers, or underscores")
        String id,

        @NotBlank(message = "displayName is required")
        @Size(max = 255)
        String displayName,

        String description,
        String icon,
        String iconColor,

        List<PropertyBinding> propertyBindings,

        List<String> implementedInterfaceIds,

        String primaryKey,
        String titleKey,
        String projectPath,
        String namespace,
        List<String> tags
) {
    public CreateObjectTypeRequest(String id, String displayName, String description, String icon,
                                   List<PropertyBinding> propertyBindings,
                                   List<String> implementedInterfaceIds,
                                   String primaryKey, String namespace, List<String> tags) {
        this(id, displayName, description, icon, null, propertyBindings,
                implementedInterfaceIds, primaryKey, null, null, namespace, tags);
    }
}
