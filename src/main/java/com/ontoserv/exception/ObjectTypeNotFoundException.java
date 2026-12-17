package com.ontoserv.exception;

public class ObjectTypeNotFoundException extends RuntimeException {
    private final String objectTypeId;

    public ObjectTypeNotFoundException(String objectTypeId) {
        super("ObjectType with id '" + objectTypeId + "' not found");
        this.objectTypeId = objectTypeId;
    }

    public String getObjectTypeId() { return objectTypeId; }
}
