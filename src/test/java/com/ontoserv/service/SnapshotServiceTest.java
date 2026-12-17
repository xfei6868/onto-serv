package com.ontoserv.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ontoserv.dto.*;
import com.ontoserv.entity.OntologySnapshot;
import com.ontoserv.exception.SnapshotNotFoundException;
import com.ontoserv.repository.OntologyRepository;
import com.ontoserv.repository.OntologySnapshotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SnapshotServiceTest {

    private static final String ONT = "test-ontology";

    @Mock
    private OntologySnapshotRepository repository;
    @Mock
    private OntologyRepository ontologyRepository;
    @Mock
    private OntologyService ontologyService;
    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private SnapshotServiceImpl service;

    @Test
    void createSnapshot() throws Exception {
        var export = new OntologyExport();
        when(ontologyService.exportOntology(ONT)).thenReturn(export);
        when(objectMapper.writeValueAsString(export)).thenReturn("{\"version\":\"1.0\"}");

        var entity = new OntologySnapshot();
        entity.setId(1L);
        entity.setVersionLabel("v1");
        entity.setDescription("test");
        entity.setOntologyId(ONT);
        entity.setData("{\"version\":\"1.0\"}");
        when(repository.save(any())).thenReturn(entity);

        var result = service.createSnapshot(ONT, new CreateSnapshotRequest("v1", "test"));
        assertEquals(1L, result.id());
        assertEquals("v1", result.versionLabel());
        assertEquals("test", result.description());
    }

    @Test
    void getSnapshot_found() throws Exception {
        var entity = new OntologySnapshot();
        entity.setId(1L);
        entity.setVersionLabel("v1");
        entity.setOntologyId(ONT);
        entity.setData("{\"version\":\"1.0\"}");
        when(repository.findById(1L)).thenReturn(java.util.Optional.of(entity));
        when(objectMapper.readValue("{\"version\":\"1.0\"}", OntologyExport.class))
                .thenReturn(new OntologyExport());

        var result = service.getSnapshot(ONT, 1L);
        assertEquals(1L, result.id());
    }

    @Test
    void getSnapshot_notFound() {
        when(repository.findById(99L)).thenReturn(java.util.Optional.empty());
        assertThrows(SnapshotNotFoundException.class, () -> service.getSnapshot(ONT, 99L));
    }

    @Test
    void listSnapshots() throws Exception {
        var entity = new OntologySnapshot();
        entity.setId(1L);
        entity.setVersionLabel("v1");
        entity.setOntologyId(ONT);
        entity.setData("{}");
        when(repository.findByOntologyIdOrderByCreatedAtDesc(ONT)).thenReturn(List.of(entity));
        when(objectMapper.readValue("{}", OntologyExport.class)).thenReturn(new OntologyExport());

        var results = service.listSnapshots(ONT);
        assertEquals(1, results.size());
    }
}
