package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.InterfaceDef;
import com.ontoserv.exception.DuplicateInterfaceException;
import com.ontoserv.exception.InterfaceNotFoundException;
import com.ontoserv.exception.InterfaceReferencedException;
import com.ontoserv.mapper.InterfaceMapper;
import com.ontoserv.repository.InterfaceRepository;
import com.ontoserv.repository.OntologyRepository;
import com.ontoserv.repository.PropertyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterfaceServiceTest {

    private static final String ONT = "test-ontology";

    @Mock
    private InterfaceRepository repository;

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private InterfaceMapper mapper;

    @Mock
    private OntologyRepository ontologyRepository;

    @InjectMocks
    private InterfaceServiceImpl service;

    private static InterfaceDef entity(String id) {
        var def = new InterfaceDef();
        def.setId(id);
        def.setOntologyId(ONT);
        def.setName("Name-" + id);
        def.setRequiredPropertyIds(List.of());
        return def;
    }

    private static InterfaceDef entity(String id, String parentId, List<String> propIds) {
        var def = new InterfaceDef();
        def.setId(id);
        def.setOntologyId(ONT);
        def.setName("Name-" + id);
        def.setParentInterfaceId(parentId);
        def.setRequiredPropertyIds(propIds);
        return def;
    }

    private static InterfaceResponse response(String id) {
        return new InterfaceResponse(id, "Name-" + id, null, null, List.of(), List.of(), null, 0, null, null);
    }

    // ---- create ----

    @Test
    void create_success() {
        var req = new CreateInterfaceRequest("iface1", "Name", null, null, List.of());
        var entity = entity("iface1");
        var resp = response("iface1");

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("iface1")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity, List.of())).thenReturn(resp);

        service.createInterface(ONT, req);
        verify(repository).save(entity);
    }

    @Test
    void create_duplicateId_throws() {
        var req = new CreateInterfaceRequest("iface1", "Name", null, null, List.of());
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("iface1")).thenReturn(true);
        assertThrows(DuplicateInterfaceException.class, () -> service.createInterface(ONT, req));
    }

    @Test
    void create_withRequiredPropertyIds_validatesExistence() {
        var req = new CreateInterfaceRequest("iface1", "Name", null, null, List.of("prop1"));
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("iface1")).thenReturn(false);
        when(propertyRepository.existsById("prop1")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.createInterface(ONT, req));
    }

    @Test
    void create_withParent_validatesParentExists() {
        var req = new CreateInterfaceRequest("iface1", "Name", null, "parent1", List.of());
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("iface1")).thenReturn(false);
        when(repository.existsById("parent1")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.createInterface(ONT, req));
    }

    @Test
    void create_selfInheritance_throws() {
        var req = new CreateInterfaceRequest("iface1", "Name", null, "iface1", List.of());
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("iface1")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.createInterface(ONT, req));
    }

    @Test
    void create_circularInheritance_throws() {
        // parent1 -> iface1 (circular: iface1 -> parent1 -> iface1)
        var req = new CreateInterfaceRequest("iface1", "Name", null, "parent1", List.of());
        var parent = entity("parent1", "iface1", List.of());

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("iface1")).thenReturn(false);
        when(repository.existsById("parent1")).thenReturn(true);
        when(repository.findById("parent1")).thenReturn(Optional.of(parent));

        assertThrows(IllegalArgumentException.class, () -> service.createInterface(ONT, req));
    }

    // ---- get ----

    @Test
    void get_found() {
        var entity = entity("iface1");
        var resp = response("iface1");
        when(repository.findById("iface1")).thenReturn(Optional.of(entity));
        when(mapper.toResponse(entity, List.of())).thenReturn(resp);

        var result = service.getInterface(ONT, "iface1");
        assertEquals("iface1", result.id());
    }

    @Test
    void get_notFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(InterfaceNotFoundException.class, () -> service.getInterface(ONT, "nonexistent"));
    }

    @Test
    void get_withInheritance_expandsProperties() {
        var child = entity("child", "parent", List.of("propChild"));
        var parent = entity("parent", null, List.of("propParent"));

        when(repository.findById("child")).thenReturn(Optional.of(child));
        when(repository.findById("parent")).thenReturn(Optional.of(parent));
        when(mapper.toResponse(eq(child), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            List<String> expanded = inv.getArgument(1);
            return new InterfaceResponse("child", "Name-child", null, "parent",
                    List.of("propChild"), expanded, null, 0, null, null);
        });

        var result = service.getInterface(ONT, "child");
        assertEquals(2, result.expandedRequiredPropertyIds().size());
        assertTrue(result.expandedRequiredPropertyIds().contains("propChild"));
        assertTrue(result.expandedRequiredPropertyIds().contains("propParent"));
    }

    // ---- update ----

    @Test
    void update_success() {
        var entity = entity("iface1");
        var req = new UpdateInterfaceRequest("NewName", null, null, List.of());
        var resp = response("iface1");

        when(repository.findById("iface1")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity, List.of())).thenReturn(resp);

        service.updateInterface(ONT, "iface1", req);
        verify(mapper).updateEntity(entity, req);
    }

    @Test
    void update_notFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(InterfaceNotFoundException.class,
                () -> service.updateInterface(ONT, "nonexistent", new UpdateInterfaceRequest("X", null, null, List.of())));
    }

    // ---- delete ----

    @Test
    void delete_success() {
        var entity = entity("iface1");
        when(repository.findById("iface1")).thenReturn(Optional.of(entity));
        service.deleteInterface(ONT, "iface1");
        verify(repository).delete(entity);
    }

    @Test
    void delete_referenced_throws() {
        var entity = entity("iface1");
        entity.setRefCount(2);
        when(repository.findById("iface1")).thenReturn(Optional.of(entity));
        assertThrows(InterfaceReferencedException.class, () -> service.deleteInterface(ONT, "iface1"));
    }

    // ---- list ----

    @Test
    void list_success() {
        var page = new PageImpl<>(List.of(entity("a"), entity("b")), PageRequest.of(0, 20), 2);
        when(repository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any(), any())).thenReturn(response("x"));

        var result = service.listInterfaces(ONT, 0, 20);
        assertEquals(2, result.totalElements());
    }

    // ---- ref count ----

    @Test
    void incrementRefCount() {
        var entity = entity("iface1");
        entity.setRefCount(1);
        when(repository.findById("iface1")).thenReturn(Optional.of(entity));
        service.incrementRefCount(ONT, "iface1");
        assertEquals(2, entity.getRefCount());
    }

    @Test
    void decrementRefCount() {
        var entity = entity("iface1");
        entity.setRefCount(3);
        when(repository.findById("iface1")).thenReturn(Optional.of(entity));
        service.decrementRefCount(ONT, "iface1");
        assertEquals(2, entity.getRefCount());
    }
}
