package com.ontoserv.controller;

import com.ontoserv.dto.*;
import com.ontoserv.service.InterfaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}/interfaces")
public class InterfaceController {

    private final InterfaceService interfaceService;

    public InterfaceController(InterfaceService interfaceService) {
        this.interfaceService = interfaceService;
    }

    @PostMapping
    public ResponseEntity<InterfaceResponse> createInterface(
            @PathVariable String ontologyId,
            @Valid @RequestBody CreateInterfaceRequest request) {
        var response = interfaceService.createInterface(ontologyId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InterfaceResponse> getInterface(
            @PathVariable String ontologyId,
            @PathVariable String id) {
        var response = interfaceService.getInterface(ontologyId, id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/implementations")
    public ResponseEntity<InterfaceImplementationsResponse> getInterfaceImplementations(
            @PathVariable String ontologyId,
            @PathVariable String id) {
        return ResponseEntity.ok(interfaceService.getInterfaceImplementations(ontologyId, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InterfaceResponse> updateInterface(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @Valid @RequestBody UpdateInterfaceRequest request) {
        var response = interfaceService.updateInterface(ontologyId, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInterface(
            @PathVariable String ontologyId,
            @PathVariable String id) {
        interfaceService.deleteInterface(ontologyId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<PagedResponse<InterfaceResponse>> listInterfaces(
            @PathVariable String ontologyId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var response = interfaceService.listInterfaces(ontologyId, page, size);
        return ResponseEntity.ok(response);
    }
}
