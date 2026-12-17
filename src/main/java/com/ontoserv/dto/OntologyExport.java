package com.ontoserv.dto;

import java.util.List;

public class OntologyExport {
    private String version = "1.0";
    private List<CreatePropertyRequest> properties = List.of();
    private List<CreateInterfaceRequest> interfaces = List.of();
    private List<CreateObjectTypeRequest> objectTypes = List.of();
    private List<CreateLinkTypeRequest> linkTypes = List.of();
    private List<CreateActionTypeRequest> actionTypes = List.of();

    public OntologyExport() {}

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public List<CreatePropertyRequest> getProperties() { return properties; }
    public void setProperties(List<CreatePropertyRequest> properties) { this.properties = properties; }

    public List<CreateInterfaceRequest> getInterfaces() { return interfaces; }
    public void setInterfaces(List<CreateInterfaceRequest> interfaces) { this.interfaces = interfaces; }

    public List<CreateObjectTypeRequest> getObjectTypes() { return objectTypes; }
    public void setObjectTypes(List<CreateObjectTypeRequest> objectTypes) { this.objectTypes = objectTypes; }

    public List<CreateLinkTypeRequest> getLinkTypes() { return linkTypes; }
    public void setLinkTypes(List<CreateLinkTypeRequest> linkTypes) { this.linkTypes = linkTypes; }

    public List<CreateActionTypeRequest> getActionTypes() { return actionTypes; }
    public void setActionTypes(List<CreateActionTypeRequest> actionTypes) { this.actionTypes = actionTypes; }
}
