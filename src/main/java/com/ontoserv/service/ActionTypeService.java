package com.ontoserv.service;

import com.ontoserv.dto.*;

public interface ActionTypeService {
    ActionTypeResponse createActionType(String ontologyId, CreateActionTypeRequest request);
    ActionTypeResponse getActionType(String ontologyId, String id);
    ActionTypeResponse updateActionType(String ontologyId, String id, UpdateActionTypeRequest request);
    void deleteActionType(String ontologyId, String id);
    PagedResponse<ActionTypeResponse> listActionTypes(String ontologyId, String targetType, String targetId, int page, int size);
}
