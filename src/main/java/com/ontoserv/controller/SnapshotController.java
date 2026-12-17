package com.ontoserv.controller;

import com.ontoserv.dto.*;
import com.ontoserv.service.SnapshotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}/snapshots")
public class SnapshotController {

    private final SnapshotService snapshotService;

    public SnapshotController(SnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    @PostMapping
    public ResponseEntity<SnapshotResponse> createSnapshot(
            @PathVariable String ontologyId,
            @Valid @RequestBody CreateSnapshotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(snapshotService.createSnapshot(ontologyId, request));
    }

    @GetMapping
    public ResponseEntity<List<SnapshotResponse>> listSnapshots(
            @PathVariable String ontologyId) {
        return ResponseEntity.ok(snapshotService.listSnapshots(ontologyId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SnapshotResponse> getSnapshot(
            @PathVariable String ontologyId,
            @PathVariable Long id) {
        return ResponseEntity.ok(snapshotService.getSnapshot(ontologyId, id));
    }
}
