package com.ontoserv.service;

import com.ontoserv.dto.*;

import java.util.List;

public interface OntologyBranchService {
    String MASTER_BRANCH = "master";

    List<OntologyBranchResponse> listBranches(String ontologyId);
    OntologyBranchResponse createBranch(String ontologyId, CreateOntologyBranchRequest request);
    void deleteBranch(String ontologyId, String branchId);
    List<MergeProposalResponse> listMergeProposals(String ontologyId, String branchId);
    MergeProposalResponse createMergeProposal(String ontologyId, String branchId, CreateMergeProposalRequest request);
    MergeProposalResponse applyMergeProposal(String ontologyId, Long proposalId);

    boolean isMaster(String branchId);
    GraphResponse getGraph(String ontologyId, String branchId, String namespace, String tags);
    SearchResponse search(String ontologyId, String branchId, String keyword, String type);

    ObjectTypeResponse createObjectType(String ontologyId, String branchId, CreateObjectTypeRequest request);
    ObjectTypeResponse getObjectType(String ontologyId, String branchId, String id);
    ObjectTypeResponse updateObjectType(String ontologyId, String branchId, String id, UpdateObjectTypeRequest request);
    void deleteObjectType(String ontologyId, String branchId, String id);
    PagedResponse<ObjectTypeResponse> listObjectTypes(String ontologyId, String branchId, String namespace, List<String> tags, int page, int size);
    ObjectTypeLinksResponse getObjectTypeLinks(String ontologyId, String branchId, String objectTypeId, String direction);
    ObjectTypeActionsResponse getObjectTypeActions(String ontologyId, String branchId, String objectTypeId);

    LinkTypeResponse createLinkType(String ontologyId, String branchId, CreateLinkTypeRequest request);
    LinkTypeResponse getLinkType(String ontologyId, String branchId, String id);
    LinkTypeResponse updateLinkType(String ontologyId, String branchId, String id, UpdateLinkTypeRequest request);
    void deleteLinkType(String ontologyId, String branchId, String id);
    PagedResponse<LinkTypeResponse> listLinkTypes(String ontologyId, String branchId, String sourceObjectTypeId, String targetObjectTypeId, int page, int size);

    ActionTypeResponse createActionType(String ontologyId, String branchId, CreateActionTypeRequest request);
    ActionTypeResponse getActionType(String ontologyId, String branchId, String id);
    ActionTypeResponse updateActionType(String ontologyId, String branchId, String id, UpdateActionTypeRequest request);
    void deleteActionType(String ontologyId, String branchId, String id);
    PagedResponse<ActionTypeResponse> listActionTypes(String ontologyId, String branchId, String targetType, String targetId, int page, int size);
}
