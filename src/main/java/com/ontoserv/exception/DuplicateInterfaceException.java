package com.ontoserv.exception;

public class DuplicateInterfaceException extends RuntimeException {
    private final String interfaceId;

    public DuplicateInterfaceException(String interfaceId) {
        super("Interface with id '" + interfaceId + "' already exists");
        this.interfaceId = interfaceId;
    }

    public String getInterfaceId() { return interfaceId; }
}
