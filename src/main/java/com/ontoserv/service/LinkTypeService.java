package com.ontoserv.service;

import com.ontoserv.dto.*;

public interface LinkTypeService {
    LinkTypeResponse createLinkType(String ontologyId, CreateLinkTypeRequest request);
    LinkTypeResponse getLinkType(String ontologyId, String id);
    LinkTypeResponse updateLinkType(String ontologyId, String id, UpdateLinkTypeRequest request);
    void deleteLinkType(String ontologyId, String id);
    PagedResponse<LinkTypeResponse> listLinkTypes(String ontologyId, String sourceId, String targetId, int page, int size);
}
