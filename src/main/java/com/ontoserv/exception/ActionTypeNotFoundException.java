package com.ontoserv.exception;

public class ActionTypeNotFoundException extends RuntimeException {
    private final String actionTypeId;
    public ActionTypeNotFoundException(String actionTypeId) {
        super("ActionType with id '" + actionTypeId + "' not found");
        this.actionTypeId = actionTypeId;
    }
    public String getActionTypeId() { return actionTypeId; }
}
