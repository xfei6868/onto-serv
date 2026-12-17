package com.ontoserv.controller;

import com.ontoserv.dto.*;
import com.ontoserv.service.LinkTypeService;
import com.ontoserv.service.OntologyBranchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}/link-types")
public class LinkTypeController {

    private final LinkTypeService linkTypeService;
    private final OntologyBranchService ontologyBranchService;

    public LinkTypeController(LinkTypeService linkTypeService, OntologyBranchService ontologyBranchService) {
        this.linkTypeService = linkTypeService;
        this.ontologyBranchService = ontologyBranchService;
    }

    @PostMapping
    public ResponseEntity<LinkTypeResponse> createLinkType(
            @PathVariable String ontologyId,
            @RequestParam(required = false, defaultValue = "master") String branch,
            @Valid @RequestBody CreateLinkTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ontologyBranchService.createLinkType(ontologyId, branch, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LinkTypeResponse> getLinkType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.getLinkType(ontologyId, branch, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LinkTypeResponse> updateLinkType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch,
            @Valid @RequestBody UpdateLinkTypeRequest request) {
        return ResponseEntity.ok(ontologyBranchService.updateLinkType(ontologyId, branch, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLinkType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        ontologyBranchService.deleteLinkType(ontologyId, branch, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<PagedResponse<LinkTypeResponse>> listLinkTypes(
            @PathVariable String ontologyId,
            @RequestParam(required = false) String sourceObjectTypeId,
            @RequestParam(required = false) String targetObjectTypeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.listLinkTypes(ontologyId, branch,
                sourceObjectTypeId, targetObjectTypeId, page, size));
    }
}
