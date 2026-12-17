package com.ontoserv.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.ontoserv.dto.*;
import com.ontoserv.service.OntologyBranchService;
import com.ontoserv.service.OntologyService;
import com.ontoserv.service.SnapshotService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
public class OntologyController {

    private final OntologyService ontologyService;
    private final OntologyBranchService ontologyBranchService;
    private final SnapshotService snapshotService;
    private final ObjectMapper jsonMapper;
    private final ObjectMapper yamlMapper;

    public OntologyController(OntologyService ontologyService, OntologyBranchService ontologyBranchService,
                              SnapshotService snapshotService) {
        this.ontologyService = ontologyService;
        this.ontologyBranchService = ontologyBranchService;
        this.snapshotService = snapshotService;
        this.jsonMapper = new ObjectMapper();
        this.yamlMapper = new ObjectMapper(new YAMLFactory());
    }

    @PostMapping("/api/ontologies")
    public ResponseEntity<OntologyResponse> createOntology(@Valid @RequestBody CreateOntologyRequest request) {
        return ResponseEntity.status(201).body(ontologyService.createOntology(request));
    }

    @GetMapping("/api/ontologies")
    public ResponseEntity<List<OntologyResponse>> listOntologies() {
        return ResponseEntity.ok(ontologyService.listOntologies());
    }

    @GetMapping("/api/ontologies/{ontologyId}")
    public ResponseEntity<OntologyResponse> getOntology(@PathVariable String ontologyId) {
        return ResponseEntity.ok(ontologyService.getOntology(ontologyId));
    }

    @PutMapping("/api/ontologies/{ontologyId}")
    public ResponseEntity<OntologyResponse> updateOntology(
            @PathVariable String ontologyId,
            @Valid @RequestBody UpdateOntologyRequest request) {
        return ResponseEntity.ok(ontologyService.updateOntology(ontologyId, request));
    }

    @DeleteMapping("/api/ontologies/{ontologyId}")
    public ResponseEntity<Void> deleteOntology(@PathVariable String ontologyId) {
        ontologyService.deleteOntology(ontologyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/ontologies/{ontologyId}/branches")
    public ResponseEntity<List<OntologyBranchResponse>> listBranches(@PathVariable String ontologyId) {
        return ResponseEntity.ok(ontologyBranchService.listBranches(ontologyId));
    }

    @PostMapping("/api/ontologies/{ontologyId}/branches")
    public ResponseEntity<OntologyBranchResponse> createBranch(
            @PathVariable String ontologyId,
            @Valid @RequestBody CreateOntologyBranchRequest request) {
        return ResponseEntity.status(201).body(ontologyBranchService.createBranch(ontologyId, request));
    }

    @DeleteMapping("/api/ontologies/{ontologyId}/branches/{branchId}")
    public ResponseEntity<Void> deleteBranch(
            @PathVariable String ontologyId,
            @PathVariable String branchId) {
        ontologyBranchService.deleteBranch(ontologyId, branchId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/ontologies/{ontologyId}/merge-proposals")
    public ResponseEntity<List<MergeProposalResponse>> listMergeProposals(
            @PathVariable String ontologyId,
            @RequestParam(required = false) String branch) {
        return ResponseEntity.ok(ontologyBranchService.listMergeProposals(ontologyId, branch));
    }

    @PostMapping("/api/ontologies/{ontologyId}/branches/{branchId}/merge-proposals")
    public ResponseEntity<MergeProposalResponse> createMergeProposal(
            @PathVariable String ontologyId,
            @PathVariable String branchId,
            @RequestBody(required = false) CreateMergeProposalRequest request) {
        return ResponseEntity.status(201).body(ontologyBranchService.createMergeProposal(
                ontologyId, branchId, request != null ? request : new CreateMergeProposalRequest(null)));
    }

    @PostMapping("/api/ontologies/{ontologyId}/merge-proposals/{proposalId}/apply")
    public ResponseEntity<MergeProposalResponse> applyMergeProposal(
            @PathVariable String ontologyId,
            @PathVariable Long proposalId) {
        return ResponseEntity.ok(ontologyBranchService.applyMergeProposal(ontologyId, proposalId));
    }

    @GetMapping("/api/ontologies/{ontologyId}/graph")
    public ResponseEntity<GraphResponse> getGraph(
            @PathVariable String ontologyId,
            @RequestParam(required = false) String namespace,
            @RequestParam(required = false) String tags,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.getGraph(ontologyId, branch, namespace, tags));
    }

    @GetMapping("/api/ontologies/{ontologyId}/search")
    public ResponseEntity<SearchResponse> search(
            @PathVariable String ontologyId,
            @RequestParam String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false, defaultValue = "master") String branch) {
        return ResponseEntity.ok(ontologyBranchService.search(ontologyId, branch, q, type));
    }

    @GetMapping("/api/ontologies/{ontologyId}/objects")
    public ResponseEntity<PagedResponse<ObjectTypeResponse>> getObjects(
            @PathVariable String ontologyId,
            @RequestParam(required = false) String namespace,
            @RequestParam(required = false) String tags,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ontologyService.getObjects(ontologyId, namespace, tags, page, size));
    }

    @GetMapping("/api/ontologies/{ontologyId}/subgraph")
    public ResponseEntity<GraphResponse> getSubgraph(
            @PathVariable String ontologyId,
            @RequestParam("object_type_id") String objectTypeId,
            @RequestParam(defaultValue = "3") int depth) {
        return ResponseEntity.ok(ontologyService.getSubgraph(ontologyId, objectTypeId, depth));
    }

    @GetMapping("/api/ontologies/{ontologyId}/export")
    public ResponseEntity<String> exportOntology(
            @PathVariable String ontologyId,
            @RequestParam(defaultValue = "json") String format) {
        OntologyExport data = ontologyService.exportOntology(ontologyId);
        try {
            if ("yaml".equalsIgnoreCase(format)) {
                String yaml = yamlMapper.writeValueAsString(data);
                return ResponseEntity.ok().contentType(MediaType.valueOf("application/yaml")).body(yaml);
            }
            String json = jsonMapper.writeValueAsString(data);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize export data", e);
        }
    }

    @PostMapping("/api/ontologies/{ontologyId}/import")
    public ResponseEntity<Void> importOntology(
            @PathVariable String ontologyId,
            @RequestBody String body,
            @RequestParam(defaultValue = "merge") String strategy) {
        try {
            OntologyExport data;
            if (body.trim().startsWith("{")) {
                data = jsonMapper.readValue(body, OntologyExport.class);
            } else {
                data = yamlMapper.readValue(body, OntologyExport.class);
            }
            if ("replace".equalsIgnoreCase(strategy)) {
                snapshotService.createSnapshot(ontologyId, new CreateSnapshotRequest(
                        "auto-before-replace-" + Instant.now().toString().replace(":", "-"),
                        "Auto-snapshot before replace import"));
            }
            ontologyService.importOntology(ontologyId, data, strategy);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to import ontology: " + e.getMessage(), e);
        }
    }
}
