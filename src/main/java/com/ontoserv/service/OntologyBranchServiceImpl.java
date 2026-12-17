package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.OntologyBranch;
import com.ontoserv.entity.OntologyBranchId;
import com.ontoserv.entity.OntologyMergeProposal;
import com.ontoserv.enums.Cardinality;
import com.ontoserv.enums.Semantic;
import com.ontoserv.enums.TargetType;
import com.ontoserv.exception.*;
import com.ontoserv.repository.OntologyBranchRepository;
import com.ontoserv.repository.OntologyMergeProposalRepository;
import com.ontoserv.repository.OntologyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@Transactional
public class OntologyBranchServiceImpl implements OntologyBranchService {

    private final OntologyBranchRepository branchRepository;
    private final OntologyMergeProposalRepository proposalRepository;
    private final OntologyRepository ontologyRepository;
    private final OntologyService ontologyService;
    private final ObjectTypeService objectTypeService;
    private final LinkTypeService linkTypeService;
    private final ActionTypeService actionTypeService;

    public OntologyBranchServiceImpl(OntologyBranchRepository branchRepository,
                                     OntologyMergeProposalRepository proposalRepository,
                                     OntologyRepository ontologyRepository,
                                     OntologyService ontologyService,
                                     ObjectTypeService objectTypeService,
                                     LinkTypeService linkTypeService,
                                     ActionTypeService actionTypeService) {
        this.branchRepository = branchRepository;
        this.proposalRepository = proposalRepository;
        this.ontologyRepository = ontologyRepository;
        this.ontologyService = ontologyService;
        this.objectTypeService = objectTypeService;
        this.linkTypeService = linkTypeService;
        this.actionTypeService = actionTypeService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OntologyBranchResponse> listBranches(String ontologyId) {
        ensureOntology(ontologyId);
        List<OntologyBranchResponse> branches = new ArrayList<>();
        branches.add(new OntologyBranchResponse(MASTER_BRANCH, ontologyId, "master",
                "Default protected branch", null, true, null, null));
        branches.addAll(branchRepository.findByOntologyIdOrderByUpdatedAtDesc(ontologyId).stream()
                .map(this::toResponse)
                .toList());
        return branches;
    }

    @Override
    public OntologyBranchResponse createBranch(String ontologyId, CreateOntologyBranchRequest request) {
        ensureOntology(ontologyId);
        if (isMaster(request.id()) || branchRepository.existsByOntologyIdAndId(ontologyId, request.id())) {
            throw new DuplicateOntologyBranchException(ontologyId, request.id());
        }
        String base = normalizeBranch(request.baseBranchId());
        OntologyExport draft = draftFor(ontologyId, base);
        OntologyBranch branch = branchRepository.save(new OntologyBranch(
                ontologyId,
                request.id(),
                request.displayName(),
                request.description(),
                base,
                draft
        ));
        return toResponse(branch);
    }

    @Override
    public void deleteBranch(String ontologyId, String branchId) {
        if (isMaster(branchId)) {
            throw new IllegalArgumentException("master branch cannot be deleted");
        }
        OntologyBranch branch = branch(ontologyId, branchId);
        branchRepository.delete(branch);
    }

    @Override
    public List<MergeProposalResponse> listMergeProposals(String ontologyId, String branchId) {
        ensureOntology(ontologyId);
        if (branchId != null && !branchId.isBlank()) {
            return proposalRepository.findByOntologyIdAndSourceBranchIdOrderByCreatedAtDesc(ontologyId, branchId)
                    .stream().map(this::toProposalResponse).toList();
        }
        return proposalRepository.findByOntologyIdOrderByCreatedAtDesc(ontologyId)
                .stream().map(this::toProposalResponse).toList();
    }

    @Override
    public MergeProposalResponse createMergeProposal(String ontologyId, String branchId, CreateMergeProposalRequest request) {
        if (isMaster(branchId)) {
            throw new IllegalArgumentException("master branch cannot create merge proposals");
        }
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyMergeProposal proposal = new OntologyMergeProposal();
        proposal.setOntologyId(ontologyId);
        proposal.setSourceBranchId(branchId);
        proposal.setTargetBranchId(MASTER_BRANCH);
        proposal.setMessage(request != null ? request.message() : null);
        proposal.setDraftData(branch.getDraftData());
        proposal.setChecks(runMergeChecks(ontologyId, branchId, branch.getDraftData()));
        proposal.setStatus(proposal.getChecks().stream().allMatch(check -> "PASS".equals(check.status())) ? "READY" : "BLOCKED");
        return toProposalResponse(proposalRepository.save(proposal));
    }

    @Override
    public MergeProposalResponse applyMergeProposal(String ontologyId, Long proposalId) {
        OntologyMergeProposal proposal = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new MergeProposalNotFoundException(proposalId));
        if (!Objects.equals(proposal.getOntologyId(), ontologyId)) {
            throw new MergeProposalNotFoundException(proposalId);
        }
        if (!"READY".equals(proposal.getStatus())) {
            throw new IllegalArgumentException("Only READY merge proposals can be applied");
        }
        proposal.setChecks(runMergeChecks(ontologyId, proposal.getSourceBranchId(), proposal.getDraftData()));
        if (proposal.getChecks().stream().anyMatch(check -> !"PASS".equals(check.status()))) {
            proposal.setStatus("BLOCKED");
            return toProposalResponse(proposalRepository.save(proposal));
        }
        ontologyService.importOntology(ontologyId, proposal.getDraftData(), "replace");
        proposal.setStatus("MERGED");
        OntologyBranch branch = branch(ontologyId, proposal.getSourceBranchId());
        branch.setBaseBranchId(MASTER_BRANCH);
        branch.setDraftData(ontologyService.exportOntology(ontologyId));
        branchRepository.save(branch);
        return toProposalResponse(proposalRepository.save(proposal));
    }

    @Override
    public boolean isMaster(String branchId) {
        return branchId == null || branchId.isBlank() || MASTER_BRANCH.equals(branchId);
    }

    @Override
    @Transactional(readOnly = true)
    public GraphResponse getGraph(String ontologyId, String branchId, String namespace, String tags) {
        if (isMaster(branchId)) return ontologyService.getGraph(ontologyId, namespace, tags);
        OntologyExport draft = draftFor(ontologyId, branchId);
        List<ObjectTypeResponse> objectTypes = draft.getObjectTypes().stream()
                .filter(ot -> matchesNamespace(ot, namespace))
                .filter(ot -> matchesTags(ot, tags))
                .map(this::toObjectTypeResponse)
                .toList();
        Set<String> visibleIds = new HashSet<>(objectTypes.stream().map(ObjectTypeResponse::id).toList());
        List<LinkTypeResponse> linkTypes = draft.getLinkTypes().stream()
                .filter(lt -> visibleIds.isEmpty() || visibleIds.contains(lt.sourceObjectTypeId()) || visibleIds.contains(lt.targetObjectTypeId()))
                .map(this::toLinkTypeResponse)
                .toList();
        List<ActionTypeResponse> actionTypes = draft.getActionTypes().stream()
                .filter(at -> visibleIds.isEmpty() || visibleIds.contains(at.targetId()) || at.targetType() == TargetType.LINK_TYPE)
                .map(this::toActionTypeResponse)
                .toList();
        return new GraphResponse(objectTypes, linkTypes, actionTypes);
    }

    @Override
    @Transactional(readOnly = true)
    public SearchResponse search(String ontologyId, String branchId, String keyword, String type) {
        if (isMaster(branchId)) return ontologyService.search(ontologyId, keyword, type);
        if (keyword == null || keyword.isBlank()) return new SearchResponse(List.of());
        String kw = keyword.toLowerCase();
        OntologyExport draft = draftFor(ontologyId, branchId);
        List<SearchResult> results = new ArrayList<>();
        if (type == null || "object_type".equalsIgnoreCase(type)) {
            draft.getObjectTypes().stream()
                    .filter(ot -> contains(ot.displayName(), kw) || contains(ot.description(), kw) || contains(ot.id(), kw))
                    .forEach(ot -> results.add(new SearchResult("OBJECT_TYPE", ot.id(), ot.displayName(), ot.description())));
        }
        if (type == null || "link_type".equalsIgnoreCase(type)) {
            draft.getLinkTypes().stream()
                    .filter(lt -> contains(lt.name(), kw) || contains(lt.id(), kw))
                    .forEach(lt -> results.add(new SearchResult("LINK_TYPE", lt.id(), lt.name(), null)));
        }
        if (type == null || "action_type".equalsIgnoreCase(type)) {
            draft.getActionTypes().stream()
                    .filter(at -> contains(at.name(), kw) || contains(at.description(), kw) || contains(at.id(), kw))
                    .forEach(at -> results.add(new SearchResult("ACTION_TYPE", at.id(), at.name(), at.description())));
        }
        return new SearchResponse(results);
    }

    @Override
    public ObjectTypeResponse createObjectType(String ontologyId, String branchId, CreateObjectTypeRequest request) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        if (findObject(draft, request.id()).isPresent()) throw new DuplicateObjectTypeException(request.id());
        if (draft.getObjectTypes().stream().anyMatch(ot -> Objects.equals(ot.displayName(), request.displayName()))) {
            throw new IllegalArgumentException("ObjectType Chinese name '" + request.displayName() + "' already exists in branch '" + branchId + "'");
        }
        List<CreateObjectTypeRequest> next = new ArrayList<>(draft.getObjectTypes());
        next.add(request);
        draft.setObjectTypes(next);
        saveDraft(branch, draft);
        return toObjectTypeResponse(request);
    }

    @Override
    @Transactional(readOnly = true)
    public ObjectTypeResponse getObjectType(String ontologyId, String branchId, String id) {
        if (isMaster(branchId)) return objectTypeService.getObjectType(ontologyId, id);
        return findObject(draftFor(ontologyId, branchId), id)
                .map(this::toObjectTypeResponse)
                .orElseThrow(() -> new ObjectTypeNotFoundException(id));
    }

    @Override
    public ObjectTypeResponse updateObjectType(String ontologyId, String branchId, String id, UpdateObjectTypeRequest request) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        CreateObjectTypeRequest existing = findObject(draft, id).orElseThrow(() -> new ObjectTypeNotFoundException(id));
        String nextId = request.id() != null && !request.id().isBlank() ? request.id() : id;
        if (!nextId.equals(id) && findObject(draft, nextId).isPresent()) throw new DuplicateObjectTypeException(nextId);
        if (draft.getObjectTypes().stream().anyMatch(ot -> !ot.id().equals(id) && Objects.equals(ot.displayName(), request.displayName()))) {
            throw new IllegalArgumentException("ObjectType Chinese name '" + request.displayName() + "' already exists in branch '" + branchId + "'");
        }
        CreateObjectTypeRequest updated = new CreateObjectTypeRequest(
                nextId, request.displayName(), request.description(), request.icon(), request.iconColor(),
                request.propertyBindings(), request.implementedInterfaceIds(), request.primaryKey(),
                request.titleKey(), request.projectPath(), request.namespace(), request.tags());
        draft.setObjectTypes(replace(draft.getObjectTypes(), id, CreateObjectTypeRequest::id, updated));
        if (!nextId.equals(id)) {
            draft.setLinkTypes(draft.getLinkTypes().stream()
                    .map(lt -> renameLinkEndpoint(lt, id, nextId))
                    .toList());
            draft.setActionTypes(draft.getActionTypes().stream()
                    .map(at -> renameActionTarget(at, TargetType.OBJECT_TYPE, id, nextId))
                    .toList());
        }
        saveDraft(branch, draft);
        return toObjectTypeResponse(updated);
    }

    @Override
    public void deleteObjectType(String ontologyId, String branchId, String id) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        if (findObject(draft, id).isEmpty()) throw new ObjectTypeNotFoundException(id);
        boolean referenced = draft.getLinkTypes().stream()
                .anyMatch(lt -> Objects.equals(lt.sourceObjectTypeId(), id) || Objects.equals(lt.targetObjectTypeId(), id))
                || draft.getActionTypes().stream()
                .anyMatch(at -> at.targetType() == TargetType.OBJECT_TYPE && Objects.equals(at.targetId(), id));
        if (referenced) throw new IllegalArgumentException("ObjectType '" + id + "' is still referenced in branch '" + branchId + "'");
        draft.setObjectTypes(remove(draft.getObjectTypes(), id, CreateObjectTypeRequest::id));
        saveDraft(branch, draft);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ObjectTypeResponse> listObjectTypes(String ontologyId, String branchId, String namespace, List<String> tags, int page, int size) {
        if (isMaster(branchId)) return objectTypeService.listObjectTypes(ontologyId, namespace, tags, page, size);
        List<ObjectTypeResponse> all = draftFor(ontologyId, branchId).getObjectTypes().stream()
                .filter(ot -> matchesNamespace(ot, namespace))
                .filter(ot -> matchesTags(ot, tags))
                .map(this::toObjectTypeResponse)
                .sorted(Comparator.comparing(ObjectTypeResponse::id))
                .toList();
        return page(all, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public ObjectTypeLinksResponse getObjectTypeLinks(String ontologyId, String branchId, String objectTypeId, String direction) {
        if (isMaster(branchId)) return objectTypeService.getObjectTypeLinks(ontologyId, objectTypeId, direction);
        OntologyExport draft = draftFor(ontologyId, branchId);
        List<LinkTypeResponse> incoming = draft.getLinkTypes().stream()
                .filter(lt -> Objects.equals(lt.targetObjectTypeId(), objectTypeId))
                .map(this::toLinkTypeResponse)
                .toList();
        List<LinkTypeResponse> outgoing = draft.getLinkTypes().stream()
                .filter(lt -> Objects.equals(lt.sourceObjectTypeId(), objectTypeId))
                .map(this::toLinkTypeResponse)
                .toList();
        String normalized = direction == null ? "both" : direction;
        return switch (normalized) {
            case "incoming" -> new ObjectTypeLinksResponse(objectTypeId, incoming, List.of());
            case "outgoing" -> new ObjectTypeLinksResponse(objectTypeId, List.of(), outgoing);
            default -> new ObjectTypeLinksResponse(objectTypeId, incoming, outgoing);
        };
    }

    @Override
    @Transactional(readOnly = true)
    public ObjectTypeActionsResponse getObjectTypeActions(String ontologyId, String branchId, String objectTypeId) {
        if (isMaster(branchId)) return objectTypeService.getObjectTypeActions(ontologyId, objectTypeId);
        List<ActionTypeResponse> actions = draftFor(ontologyId, branchId).getActionTypes().stream()
                .filter(at -> at.targetType() == TargetType.OBJECT_TYPE && Objects.equals(at.targetId(), objectTypeId))
                .map(this::toActionTypeResponse)
                .toList();
        return new ObjectTypeActionsResponse(objectTypeId, actions);
    }

    @Override
    public LinkTypeResponse createLinkType(String ontologyId, String branchId, CreateLinkTypeRequest request) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        if (findLink(draft, request.id()).isPresent()) throw new DuplicateLinkTypeException(request.id());
        ensureObjectInDraft(draft, request.sourceObjectTypeId());
        ensureObjectInDraft(draft, request.targetObjectTypeId());
        List<CreateLinkTypeRequest> next = new ArrayList<>(draft.getLinkTypes());
        next.add(request);
        draft.setLinkTypes(next);
        saveDraft(branch, draft);
        return toLinkTypeResponse(request);
    }

    @Override
    @Transactional(readOnly = true)
    public LinkTypeResponse getLinkType(String ontologyId, String branchId, String id) {
        if (isMaster(branchId)) return linkTypeService.getLinkType(ontologyId, id);
        return findLink(draftFor(ontologyId, branchId), id)
                .map(this::toLinkTypeResponse)
                .orElseThrow(() -> new LinkTypeNotFoundException(id));
    }

    @Override
    public LinkTypeResponse updateLinkType(String ontologyId, String branchId, String id, UpdateLinkTypeRequest request) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        CreateLinkTypeRequest existing = findLink(draft, id).orElseThrow(() -> new LinkTypeNotFoundException(id));
        CreateLinkTypeRequest updated = new CreateLinkTypeRequest(
                existing.id(), request.name(), existing.sourceObjectTypeId(), existing.targetObjectTypeId(),
                request.cardinality(), request.reverseName(), request.bidirectional(), request.semantic(),
                request.propertyBindings());
        draft.setLinkTypes(replace(draft.getLinkTypes(), id, CreateLinkTypeRequest::id, updated));
        saveDraft(branch, draft);
        return toLinkTypeResponse(updated);
    }

    @Override
    public void deleteLinkType(String ontologyId, String branchId, String id) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        if (findLink(draft, id).isEmpty()) throw new LinkTypeNotFoundException(id);
        draft.setLinkTypes(remove(draft.getLinkTypes(), id, CreateLinkTypeRequest::id));
        draft.setActionTypes(draft.getActionTypes().stream()
                .filter(at -> !(at.targetType() == TargetType.LINK_TYPE && Objects.equals(at.targetId(), id)))
                .toList());
        saveDraft(branch, draft);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LinkTypeResponse> listLinkTypes(String ontologyId, String branchId, String sourceObjectTypeId, String targetObjectTypeId, int page, int size) {
        if (isMaster(branchId)) return linkTypeService.listLinkTypes(ontologyId, sourceObjectTypeId, targetObjectTypeId, page, size);
        List<LinkTypeResponse> all = draftFor(ontologyId, branchId).getLinkTypes().stream()
                .filter(lt -> sourceObjectTypeId == null || Objects.equals(lt.sourceObjectTypeId(), sourceObjectTypeId))
                .filter(lt -> targetObjectTypeId == null || Objects.equals(lt.targetObjectTypeId(), targetObjectTypeId))
                .map(this::toLinkTypeResponse)
                .sorted(Comparator.comparing(LinkTypeResponse::id))
                .toList();
        return page(all, page, size);
    }

    @Override
    public ActionTypeResponse createActionType(String ontologyId, String branchId, CreateActionTypeRequest request) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        if (findAction(draft, request.id()).isPresent()) throw new DuplicateActionTypeException(request.id());
        List<CreateActionTypeRequest> next = new ArrayList<>(draft.getActionTypes());
        next.add(request);
        draft.setActionTypes(next);
        saveDraft(branch, draft);
        return toActionTypeResponse(request);
    }

    @Override
    @Transactional(readOnly = true)
    public ActionTypeResponse getActionType(String ontologyId, String branchId, String id) {
        if (isMaster(branchId)) return actionTypeService.getActionType(ontologyId, id);
        return findAction(draftFor(ontologyId, branchId), id)
                .map(this::toActionTypeResponse)
                .orElseThrow(() -> new ActionTypeNotFoundException(id));
    }

    @Override
    public ActionTypeResponse updateActionType(String ontologyId, String branchId, String id, UpdateActionTypeRequest request) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        findAction(draft, id).orElseThrow(() -> new ActionTypeNotFoundException(id));
        CreateActionTypeRequest updated = new CreateActionTypeRequest(id, request.name(), request.description(),
                request.targetType(), request.targetId(), request.parameters(), request.precondition(),
                request.effect(), request.requiredRoles());
        draft.setActionTypes(replace(draft.getActionTypes(), id, CreateActionTypeRequest::id, updated));
        saveDraft(branch, draft);
        return toActionTypeResponse(updated);
    }

    @Override
    public void deleteActionType(String ontologyId, String branchId, String id) {
        ensureWritableBranch(branchId);
        OntologyBranch branch = branch(ontologyId, branchId);
        OntologyExport draft = branch.getDraftData();
        if (findAction(draft, id).isEmpty()) throw new ActionTypeNotFoundException(id);
        draft.setActionTypes(remove(draft.getActionTypes(), id, CreateActionTypeRequest::id));
        saveDraft(branch, draft);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ActionTypeResponse> listActionTypes(String ontologyId, String branchId, String targetType, String targetId, int page, int size) {
        if (isMaster(branchId)) return actionTypeService.listActionTypes(ontologyId, targetType, targetId, page, size);
        TargetType parsed = targetType != null && !targetType.isBlank() ? TargetType.valueOf(targetType) : null;
        List<ActionTypeResponse> all = draftFor(ontologyId, branchId).getActionTypes().stream()
                .filter(at -> parsed == null || at.targetType() == parsed)
                .filter(at -> targetId == null || Objects.equals(at.targetId(), targetId))
                .map(this::toActionTypeResponse)
                .sorted(Comparator.comparing(ActionTypeResponse::id))
                .toList();
        return page(all, page, size);
    }

    private void ensureOntology(String ontologyId) {
        if (!ontologyRepository.existsById(ontologyId)) throw new OntologyNotFoundException(ontologyId);
    }

    private void ensureWritableBranch(String branchId) {
        if (isMaster(branchId)) {
            throw new IllegalArgumentException("master branch is protected. Create or switch to a working branch before changing ontology definitions.");
        }
    }

    private OntologyBranch branch(String ontologyId, String branchId) {
        ensureOntology(ontologyId);
        return branchRepository.findById(new OntologyBranchId(ontologyId, branchId))
                .orElseThrow(() -> new OntologyBranchNotFoundException(ontologyId, branchId));
    }

    private OntologyExport draftFor(String ontologyId, String branchId) {
        if (isMaster(branchId)) return ontologyService.exportOntology(ontologyId);
        return branch(ontologyId, branchId).getDraftData();
    }

    private String normalizeBranch(String branchId) {
        return isMaster(branchId) ? MASTER_BRANCH : branchId;
    }

    private OntologyBranchResponse toResponse(OntologyBranch branch) {
        return new OntologyBranchResponse(branch.getId(), branch.getOntologyId(), branch.getDisplayName(),
                branch.getDescription(), branch.getBaseBranchId(), false, branch.getCreatedAt(), branch.getUpdatedAt());
    }

    private MergeProposalResponse toProposalResponse(OntologyMergeProposal proposal) {
        return new MergeProposalResponse(proposal.getId(), proposal.getOntologyId(), proposal.getSourceBranchId(),
                proposal.getTargetBranchId(), proposal.getStatus(), proposal.getMessage(), proposal.getChecks(),
                proposal.getCreatedAt(), proposal.getUpdatedAt());
    }

    private List<MergeCheckResult> runMergeChecks(String ontologyId, String branchId, OntologyExport draft) {
        List<MergeCheckResult> checks = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        Set<String> objectIds = new HashSet<>();
        Set<String> objectNames = new HashSet<>();
        Set<String> linkIds = new HashSet<>();
        Set<String> actionIds = new HashSet<>();

        for (CreateObjectTypeRequest object : draft.getObjectTypes()) {
            if (object.id() == null || object.id().isBlank()) failures.add("ObjectType id is required");
            if (!objectIds.add(object.id())) failures.add("Duplicate ObjectType id: " + object.id());
            if (object.displayName() == null || object.displayName().isBlank()) failures.add("ObjectType displayName is required: " + object.id());
            if (!objectNames.add(object.displayName())) failures.add("Duplicate ObjectType Chinese name: " + object.displayName());
            if (object.primaryKey() == null || object.primaryKey().isBlank()) failures.add("ObjectType missing primary key: " + object.id());
            if (object.titleKey() == null || object.titleKey().isBlank()) failures.add("ObjectType missing title key: " + object.id());
        }

        for (CreateLinkTypeRequest link : draft.getLinkTypes()) {
            if (!linkIds.add(link.id())) failures.add("Duplicate LinkType id: " + link.id());
            if (!objectIds.contains(link.sourceObjectTypeId())) failures.add("LinkType source missing: " + link.id() + " -> " + link.sourceObjectTypeId());
            if (!objectIds.contains(link.targetObjectTypeId())) failures.add("LinkType target missing: " + link.id() + " -> " + link.targetObjectTypeId());
            if (Objects.equals(link.sourceObjectTypeId(), link.targetObjectTypeId())) failures.add("LinkType cannot self-link: " + link.id());
        }

        for (CreateActionTypeRequest action : draft.getActionTypes()) {
            if (!actionIds.add(action.id())) failures.add("Duplicate ActionType id: " + action.id());
            if (action.targetType() == TargetType.OBJECT_TYPE && !objectIds.contains(action.targetId())) {
                failures.add("ActionType object target missing: " + action.id() + " -> " + action.targetId());
            }
            if (action.targetType() == TargetType.LINK_TYPE && !linkIds.contains(action.targetId())) {
                failures.add("ActionType link target missing: " + action.id() + " -> " + action.targetId());
            }
        }

        checks.add(new MergeCheckResult(
                "structural-integrity",
                "Structural integrity",
                failures.isEmpty() ? "PASS" : "FAIL",
                failures.isEmpty() ? "All object, link, and action references are valid." : String.join("; ", failures)
        ));

        OntologyExport master = ontologyService.exportOntology(ontologyId);
        int objectDelta = draft.getObjectTypes().size() - master.getObjectTypes().size();
        int linkDelta = draft.getLinkTypes().size() - master.getLinkTypes().size();
        int actionDelta = draft.getActionTypes().size() - master.getActionTypes().size();
        checks.add(new MergeCheckResult(
                "diff-summary",
                "Diff summary",
                "PASS",
                "Branch " + branchId + " changes vs master: objects " + signed(objectDelta)
                        + ", links " + signed(linkDelta) + ", actions " + signed(actionDelta) + "."
        ));

        return checks;
    }

    private String signed(int value) {
        return value >= 0 ? "+" + value : String.valueOf(value);
    }

    private void saveDraft(OntologyBranch branch, OntologyExport draft) {
        branch.setDraftData(draft);
        branchRepository.save(branch);
    }

    private ObjectTypeResponse toObjectTypeResponse(CreateObjectTypeRequest request) {
        return new ObjectTypeResponse(request.id(), request.displayName(), request.description(),
                request.icon(), request.iconColor(), list(request.propertyBindings()),
                list(request.implementedInterfaceIds()), request.primaryKey(), request.titleKey(),
                request.projectPath(), request.namespace(), list(request.tags()), Instant.now(), Instant.now());
    }

    private LinkTypeResponse toLinkTypeResponse(CreateLinkTypeRequest request) {
        return new LinkTypeResponse(request.id(), request.name(), request.sourceObjectTypeId(), request.targetObjectTypeId(),
                request.cardinality() != null ? request.cardinality() : Cardinality.ONE_TO_MANY,
                request.reverseName(), request.bidirectional() == null || request.bidirectional(),
                request.semantic() != null ? request.semantic() : Semantic.NONE,
                list(request.propertyBindings()), Instant.now(), Instant.now());
    }

    private ActionTypeResponse toActionTypeResponse(CreateActionTypeRequest request) {
        return new ActionTypeResponse(request.id(), request.name(), request.description(), request.targetType(),
                request.targetId(), list(request.parameters()), request.precondition(),
                request.effect(), list(request.requiredRoles()), Instant.now(), Instant.now());
    }

    private Optional<CreateObjectTypeRequest> findObject(OntologyExport draft, String id) {
        return draft.getObjectTypes().stream().filter(item -> Objects.equals(item.id(), id)).findFirst();
    }

    private Optional<CreateLinkTypeRequest> findLink(OntologyExport draft, String id) {
        return draft.getLinkTypes().stream().filter(item -> Objects.equals(item.id(), id)).findFirst();
    }

    private Optional<CreateActionTypeRequest> findAction(OntologyExport draft, String id) {
        return draft.getActionTypes().stream().filter(item -> Objects.equals(item.id(), id)).findFirst();
    }

    private void ensureObjectInDraft(OntologyExport draft, String id) {
        if (findObject(draft, id).isEmpty()) throw new IllegalArgumentException("ObjectType '" + id + "' does not exist in branch draft");
    }

    private CreateLinkTypeRequest renameLinkEndpoint(CreateLinkTypeRequest lt, String oldId, String nextId) {
        return new CreateLinkTypeRequest(lt.id(), lt.name(),
                Objects.equals(lt.sourceObjectTypeId(), oldId) ? nextId : lt.sourceObjectTypeId(),
                Objects.equals(lt.targetObjectTypeId(), oldId) ? nextId : lt.targetObjectTypeId(),
                lt.cardinality(), lt.reverseName(), lt.bidirectional(), lt.semantic(), lt.propertyBindings());
    }

    private CreateActionTypeRequest renameActionTarget(CreateActionTypeRequest at, TargetType targetType, String oldId, String nextId) {
        if (at.targetType() != targetType || !Objects.equals(at.targetId(), oldId)) return at;
        return new CreateActionTypeRequest(at.id(), at.name(), at.description(), at.targetType(), nextId,
                at.parameters(), at.precondition(), at.effect(), at.requiredRoles());
    }

    private boolean matchesNamespace(CreateObjectTypeRequest request, String namespace) {
        return namespace == null || namespace.isBlank() || Objects.equals(request.namespace(), namespace);
    }

    private boolean matchesTags(CreateObjectTypeRequest request, String tags) {
        if (tags == null || tags.isBlank()) return true;
        Set<String> required = new HashSet<>(Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList());
        return request.tags() != null && request.tags().containsAll(required);
    }

    private boolean matchesTags(CreateObjectTypeRequest request, List<String> tags) {
        return tags == null || tags.isEmpty() || (request.tags() != null && request.tags().containsAll(tags));
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword);
    }

    private <T> List<T> list(List<T> source) {
        return source != null ? source : List.of();
    }

    private <T> List<T> replace(List<T> source, String id, java.util.function.Function<T, String> idFn, T item) {
        return source.stream().map(existing -> Objects.equals(idFn.apply(existing), id) ? item : existing).toList();
    }

    private <T> List<T> remove(List<T> source, String id, java.util.function.Function<T, String> idFn) {
        return source.stream().filter(existing -> !Objects.equals(idFn.apply(existing), id)).toList();
    }

    private <T> PagedResponse<T> page(List<T> all, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        int from = Math.min(safePage * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        return new PagedResponse<>(all.subList(from, to), safePage, safeSize, all.size(),
                (int) Math.ceil((double) all.size() / safeSize));
    }
}
