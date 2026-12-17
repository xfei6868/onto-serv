package com.ontoserv.exception;

public class PropertyNotFoundException extends RuntimeException {
    private final String propertyId;

    public PropertyNotFoundException(String propertyId) {
        super("Property with id '" + propertyId + "' not found");
        this.propertyId = propertyId;
    }

    public String getPropertyId() { return propertyId; }
}
