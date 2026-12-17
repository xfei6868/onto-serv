package com.ontoserv.exception;

public class DuplicateLinkTypeException extends RuntimeException {
    private final String linkTypeId;
    public DuplicateLinkTypeException(String linkTypeId) {
        super("LinkType with id '" + linkTypeId + "' already exists");
        this.linkTypeId = linkTypeId;
    }
    public String getLinkTypeId() { return linkTypeId; }
}
