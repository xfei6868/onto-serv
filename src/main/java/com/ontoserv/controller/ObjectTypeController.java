package com.ontoserv.controller;

import com.ontoserv.dto.*;
import com.ontoserv.service.OntologyBranchService;
import com.ontoserv.service.ObjectTypeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}/object-types")
public class ObjectTypeController {

    private final ObjectTypeService objectTypeService;
    private final OntologyBranchService ontologyBranchService;

    public ObjectTypeController(ObjectTypeService objectTypeService, OntologyBranchService ontologyBranchService) {
        this.objectTypeService = objectTypeService;
        this.ontologyBranchService = ontologyBranchService;
    }

    @PostMapping
    public ResponseEntity<ObjectTypeResponse> createObjectType(
            @PathVariable String ontologyId,
            @RequestParam(required = false, defaultValue = "master") String branch,
            @Valid @RequestBody CreateObjectTypeRequest request) {
        var response = ontologyBranchService.createObjectType(ontologyId, branch, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ObjectTypeResponse> getObjectType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        var response = ontologyBranchService.getObjectType(ontologyId, branch, id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ObjectTypeResponse> updateObjectType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch,
            @Valid @RequestBody UpdateObjectTypeRequest request) {
        var response = ontologyBranchService.updateObjectType(ontologyId, branch, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteObjectType(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        ontologyBranchService.deleteObjectType(ontologyId, branch, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ObjectTypeResponse>> listObjectTypes(
            @PathVariable String ontologyId,
            @RequestParam(required = false) String namespace,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        var response = ontologyBranchService.listObjectTypes(ontologyId, branch, namespace, tags, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/interfaces")
    public ResponseEntity<List<InterfaceStatusResponse>> getInterfaces(
            @PathVariable String ontologyId,
            @PathVariable String id) {
        var response = objectTypeService.getInterfacesOfObjectType(ontologyId, id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/links")
    public ResponseEntity<ObjectTypeLinksResponse> getLinks(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "both") String direction,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.getObjectTypeLinks(ontologyId, branch, id, direction));
    }

    @GetMapping("/{id}/actions")
    public ResponseEntity<ObjectTypeActionsResponse> getActions(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.getObjectTypeActions(ontologyId, branch, id));
    }

    @PutMapping("/{id}/interfaces")
    public ResponseEntity<List<InterfaceStatusResponse>> setInterfaces(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @RequestBody SetInterfacesRequest request) {
        var response = objectTypeService.setInterfacesOfObjectType(ontologyId, id, request.interfaceIds());
        return ResponseEntity.ok(response);
    }
}
