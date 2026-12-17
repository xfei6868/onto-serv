package com.ontoserv.exception;

public class DuplicateActionTypeException extends RuntimeException {
    private final String actionTypeId;
    public DuplicateActionTypeException(String actionTypeId) {
        super("ActionType with id '" + actionTypeId + "' already exists");
        this.actionTypeId = actionTypeId;
    }
    public String getActionTypeId() { return actionTypeId; }
}
