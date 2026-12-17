package com.ontoserv.exception;

import java.util.List;

public class ObjectTypeReferencedException extends RuntimeException {
    private final String objectTypeId;
    private final List<String> linkTypeIds;
    private final List<String> actionTypeIds;

    public ObjectTypeReferencedException(String objectTypeId, List<String> linkTypeIds, List<String> actionTypeIds) {
        super("ObjectType '" + objectTypeId + "' is referenced by " +
                linkTypeIds.size() + " LinkType(s) and " + actionTypeIds.size() + " ActionType(s)");
        this.objectTypeId = objectTypeId;
        this.linkTypeIds = linkTypeIds;
        this.actionTypeIds = actionTypeIds;
    }

    public String getObjectTypeId() { return objectTypeId; }
    public List<String> getLinkTypeIds() { return linkTypeIds; }
    public List<String> getActionTypeIds() { return actionTypeIds; }
}
