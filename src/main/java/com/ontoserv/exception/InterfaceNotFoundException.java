package com.ontoserv.exception;

public class InterfaceNotFoundException extends RuntimeException {
    private final String interfaceId;

    public InterfaceNotFoundException(String interfaceId) {
        super("Interface with id '" + interfaceId + "' not found");
        this.interfaceId = interfaceId;
    }

    public String getInterfaceId() { return interfaceId; }
}
