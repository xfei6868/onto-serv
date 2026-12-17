package com.ontoserv.exception;

public class DuplicatePropertyException extends RuntimeException {
    private final String propertyId;

    public DuplicatePropertyException(String propertyId) {
        super("Property with id '" + propertyId + "' already exists");
        this.propertyId = propertyId;
    }

    public String getPropertyId() { return propertyId; }
}
