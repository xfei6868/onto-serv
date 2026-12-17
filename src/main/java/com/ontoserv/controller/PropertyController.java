package com.ontoserv.controller;

import com.ontoserv.dto.*;
import com.ontoserv.enums.DataType;
import com.ontoserv.service.PropertyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ontologies/{ontologyId}/properties")
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @PostMapping
    public ResponseEntity<PropertyResponse> createProperty(
            @PathVariable String ontologyId,
            @Valid @RequestBody CreatePropertyRequest request) {
        var response = propertyService.createProperty(ontologyId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PropertyResponse> getProperty(
            @PathVariable String ontologyId,
            @PathVariable String id) {
        var response = propertyService.getProperty(ontologyId, id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/references")
    public ResponseEntity<PropertyReferencesResponse> getPropertyReferences(
            @PathVariable String ontologyId,
            @PathVariable String id) {
        return ResponseEntity.ok(propertyService.getPropertyReferences(ontologyId, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PropertyResponse> updateProperty(
            @PathVariable String ontologyId,
            @PathVariable String id,
            @Valid @RequestBody UpdatePropertyRequest request) {
        var response = propertyService.updateProperty(ontologyId, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProperty(
            @PathVariable String ontologyId,
            @PathVariable String id) {
        propertyService.deleteProperty(ontologyId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<PagedResponse<PropertyResponse>> listProperties(
            @PathVariable String ontologyId,
            @RequestParam(required = false) DataType dataType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var response = propertyService.listProperties(ontologyId, dataType, page, size);
        return ResponseEntity.ok(response);
    }
}
