package com.ontoserv.dto;

import com.ontoserv.enums.DataType;

import java.util.Map;

public record PropertyBinding(
        String propertyId,
        String localId,
        String name,
        DataType dataType,
        Map<String, Object> validationRules,
        Integer position,
        Boolean fullTextSearch,
        String description,
        Boolean overrideRequired,
        Object overrideDefault,
        Boolean overrideIndex
) {
    public PropertyBinding(String propertyId, Boolean overrideRequired, Object overrideDefault, Boolean overrideIndex) {
        this(propertyId, null, null, null, null, null, null, null, overrideRequired, overrideDefault, overrideIndex);
    }

    public PropertyBinding(String propertyId, String localId, String name, DataType dataType,
                           Map<String, Object> validationRules, Boolean overrideRequired,
                           Object overrideDefault, Boolean overrideIndex) {
        this(propertyId, localId, name, dataType, validationRules, null, null, null,
                overrideRequired, overrideDefault, overrideIndex);
    }
}
