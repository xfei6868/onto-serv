package com.ontoserv.dto;

public record ActionParameter(
        String name,
        String propertyId,
        Boolean required,
        Object defaultValue
) {}
