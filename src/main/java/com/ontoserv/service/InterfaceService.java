package com.ontoserv.service;

import com.ontoserv.dto.*;

public interface InterfaceService {
    InterfaceResponse createInterface(String ontologyId, CreateInterfaceRequest request);
    InterfaceResponse getInterface(String ontologyId, String id);
    InterfaceResponse updateInterface(String ontologyId, String id, UpdateInterfaceRequest request);
    void deleteInterface(String ontologyId, String id);
    PagedResponse<InterfaceResponse> listInterfaces(String ontologyId, int page, int size);
    void incrementRefCount(String ontologyId, String id);
    void decrementRefCount(String ontologyId, String id);
    java.util.List<String> getExpandedRequiredPropertyIds(String ontologyId, String interfaceId);
    InterfaceImplementationsResponse getInterfaceImplementations(String ontologyId, String id);
}
