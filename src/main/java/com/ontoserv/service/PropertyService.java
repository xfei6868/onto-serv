package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.enums.DataType;

public interface PropertyService {
    PropertyResponse createProperty(String ontologyId, CreatePropertyRequest request);
    PropertyResponse getProperty(String ontologyId, String id);
    PropertyResponse updateProperty(String ontologyId, String id, UpdatePropertyRequest request);
    void deleteProperty(String ontologyId, String id);
    PagedResponse<PropertyResponse> listProperties(String ontologyId, DataType dataType, int page, int size);
    void incrementRefCount(String ontologyId, String id);
    void decrementRefCount(String ontologyId, String id);
    PropertyReferencesResponse getPropertyReferences(String ontologyId, String id);
}
