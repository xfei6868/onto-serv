package com.ontoserv.exception;

public class DuplicateObjectTypeException extends RuntimeException {
    private final String objectTypeId;

    public DuplicateObjectTypeException(String objectTypeId) {
        super("ObjectType with id '" + objectTypeId + "' already exists");
        this.objectTypeId = objectTypeId;
    }

    public String getObjectTypeId() { return objectTypeId; }
}
