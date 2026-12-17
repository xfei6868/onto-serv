package com.ontoserv.exception;

public class InterfaceReferencedException extends RuntimeException {
    private final String interfaceId;
    private final int refCount;

    public InterfaceReferencedException(String interfaceId, int refCount) {
        super("Interface with id '" + interfaceId + "' is referenced by " + refCount + " type(s) and cannot be deleted");
        this.interfaceId = interfaceId;
        this.refCount = refCount;
    }

    public String getInterfaceId() { return interfaceId; }
    public int getRefCount() { return refCount; }
}
