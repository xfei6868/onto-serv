package com.ontoserv.exception;

public class PropertyReferencedException extends RuntimeException {
    private final String propertyId;
    private final int refCount;

    public PropertyReferencedException(String propertyId, int refCount) {
        super("Property with id '" + propertyId + "' is referenced by " + refCount + " type(s) and cannot be deleted");
        this.propertyId = propertyId;
        this.refCount = refCount;
    }

    public String getPropertyId() { return propertyId; }
    public int getRefCount() { return refCount; }
}
