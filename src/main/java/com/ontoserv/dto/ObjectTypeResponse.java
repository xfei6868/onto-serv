package com.ontoserv.dto;

import java.time.Instant;
import java.util.List;

public record ObjectTypeResponse(
        String id,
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
        List<String> tags,
        Instant createdAt,
        Instant updatedAt
) {
    public ObjectTypeResponse(String id, String displayName, String description, String icon,
                              List<PropertyBinding> propertyBindings,
                              List<String> implementedInterfaceIds,
                              String primaryKey, String namespace, List<String> tags,
                              Instant createdAt, Instant updatedAt) {
        this(id, displayName, description, icon, null, propertyBindings,
                implementedInterfaceIds, primaryKey, null, null, namespace, tags,
                createdAt, updatedAt);
    }
}
