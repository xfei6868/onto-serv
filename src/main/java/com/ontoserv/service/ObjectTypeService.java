package com.ontoserv.service;

import com.ontoserv.dto.*;

import java.util.List;

public interface ObjectTypeService {
    ObjectTypeResponse createObjectType(String ontologyId, CreateObjectTypeRequest request);
    ObjectTypeResponse getObjectType(String ontologyId, String id);
    ObjectTypeResponse updateObjectType(String ontologyId, String id, UpdateObjectTypeRequest request);
    void deleteObjectType(String ontologyId, String id);
    PagedResponse<ObjectTypeResponse> listObjectTypes(String ontologyId, String namespace, List<String> tags, int page, int size);
    List<InterfaceStatusResponse> getInterfacesOfObjectType(String ontologyId, String objectTypeId);
    List<InterfaceStatusResponse> setInterfacesOfObjectType(String ontologyId, String objectTypeId, List<String> interfaceIds);
    ObjectTypeLinksResponse getObjectTypeLinks(String ontologyId, String id, String direction);
    ObjectTypeActionsResponse getObjectTypeActions(String ontologyId, String id);
}
