package com.ontoserv.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ontoserv.dto.CreateSnapshotRequest;
import com.ontoserv.dto.OntologyExport;
import com.ontoserv.dto.SnapshotResponse;
import com.ontoserv.entity.OntologySnapshot;
import com.ontoserv.exception.SnapshotNotFoundException;
import com.ontoserv.repository.OntologySnapshotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SnapshotServiceImpl implements SnapshotService {

    private final OntologySnapshotRepository repository;
    private final OntologyService ontologyService;
    private final ObjectMapper objectMapper;

    public SnapshotServiceImpl(OntologySnapshotRepository repository,
                                OntologyService ontologyService,
                                ObjectMapper objectMapper) {
        this.repository = repository;
        this.ontologyService = ontologyService;
        this.objectMapper = objectMapper;
    }

    @Override
    public SnapshotResponse createSnapshot(String ontologyId, CreateSnapshotRequest request) {
        try {
            OntologyExport data = ontologyService.exportOntology(ontologyId);
            OntologySnapshot entity = new OntologySnapshot();
            entity.setVersionLabel(request.versionLabel());
            entity.setDescription(request.description());
            entity.setOntologyId(ontologyId);
            entity.setData(objectMapper.writeValueAsString(data));
            entity = repository.save(entity);
            return new SnapshotResponse(entity.getId(), entity.getVersionLabel(),
                    entity.getDescription(), entity.getCreatedAt(), data);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create snapshot: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SnapshotResponse getSnapshot(String ontologyId, Long id) {
        OntologySnapshot entity = repository.findById(id)
                .orElseThrow(() -> new SnapshotNotFoundException(id));
        if (!entity.getOntologyId().equals(ontologyId)) {
            throw new SnapshotNotFoundException(id);
        }
        try {
            OntologyExport data = objectMapper.readValue(entity.getData(), OntologyExport.class);
            return new SnapshotResponse(entity.getId(), entity.getVersionLabel(),
                    entity.getDescription(), entity.getCreatedAt(), data);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize snapshot data", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<SnapshotResponse> listSnapshots(String ontologyId) {
        return repository.findByOntologyIdOrderByCreatedAtDesc(ontologyId).stream()
                .map(entity -> {
                    try {
                        OntologyExport data = objectMapper.readValue(entity.getData(), OntologyExport.class);
                        return new SnapshotResponse(entity.getId(), entity.getVersionLabel(),
                                entity.getDescription(), entity.getCreatedAt(), data);
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to deserialize snapshot data", e);
                    }
                })
                .toList();
    }
}
