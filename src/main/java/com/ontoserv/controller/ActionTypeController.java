package com.ontoserv.controller;

import com.ontoserv.dto.*;
import com.ontoserv.service.ActionTypeService;
import com.ontoserv.service.OntologyBranchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}/action-types")
public class ActionTypeController {

    private final ActionTypeService actionTypeService;
    private final OntologyBranchService ontologyBranchService;

    public ActionTypeController(ActionTypeService actionTypeService, OntologyBranchService ontologyBranchService) {
        this.actionTypeService = actionTypeService;
        this.ontologyBranchService = ontologyBranchService;
    }

    @PostMapping
    public ResponseEntity<ActionTypeResponse> createActionType(
            @PathVariable String ontologyId,
            @RequestParam(required = false, defaultValue = "master") String branch,
            @Valid @RequestBody CreateActionTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ontologyBranchService.createActionType(ontologyId, branch, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActionTypeResponse> getActionType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.getActionType(ontologyId, branch, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ActionTypeResponse> updateActionType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch,
            @Valid @RequestBody UpdateActionTypeRequest request) {
        return ResponseEntity.ok(ontologyBranchService.updateActionType(ontologyId, branch, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteActionType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        ontologyBranchService.deleteActionType(ontologyId, branch, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ActionTypeResponse>> listActionTypes(
            @PathVariable String ontologyId,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String targetId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.listActionTypes(ontologyId, branch,
                targetType, targetId, page, size));
    }
}
