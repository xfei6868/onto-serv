package com.ontoserv.exception;

public class LinkTypeNotFoundException extends RuntimeException {
    private final String linkTypeId;
    public LinkTypeNotFoundException(String linkTypeId) {
        super("LinkType with id '" + linkTypeId + "' not found");
        this.linkTypeId = linkTypeId;
    }
    public String getLinkTypeId() { return linkTypeId; }
}
