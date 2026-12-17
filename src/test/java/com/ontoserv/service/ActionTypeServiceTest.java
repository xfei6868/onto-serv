package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.ActionType;
import com.ontoserv.enums.TargetType;
import com.ontoserv.exception.ActionTypeNotFoundException;
import com.ontoserv.exception.DuplicateActionTypeException;
import com.ontoserv.mapper.ActionTypeMapper;
import com.ontoserv.repository.ActionTypeRepository;
import com.ontoserv.repository.OntologyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActionTypeServiceTest {

    private static final String ONT = "test-ontology";

    @Mock
    private ActionTypeRepository repository;

    @Mock
    private ObjectTypeService objectTypeService;

    @Mock
    private LinkTypeService linkTypeService;

    @Mock
    private PropertyService propertyService;

    @Mock
    private ActionTypeMapper mapper;

    @Mock
    private OntologyRepository ontologyRepository;

    @InjectMocks
    private ActionTypeServiceImpl service;

    private static ActionType entity(String id) {
        var at = new ActionType();
        at.setId(id);
        at.setOntologyId(ONT);
        at.setName("Action-" + id);
        at.setTargetType(TargetType.OBJECT_TYPE);
        at.setTargetId("target");
        at.setParameters(List.of());
        return at;
    }

    private static ActionTypeResponse response(String id) {
        return new ActionTypeResponse(id, "Action-" + id, null,
                TargetType.OBJECT_TYPE, "target", List.of(), null, null, List.of(),
                Instant.now(), Instant.now());
    }

    // ---- create ----

    @Test
    void create_success_objectType() {
        var param = new ActionParameter("input", "prop1", true, null);
        var req = new CreateActionTypeRequest("act1", "MyAction", null, TargetType.OBJECT_TYPE,
                "user", List.of(param), Map.of("check", true), Map.of("write", true), List.of("admin"));

        var entity = entity("act1");
        entity.setParameters(List.of(param));
        entity.setPrecondition(Map.of("check", true));
        entity.setEffect(Map.of("write", true));
        entity.setRequiredRoles(List.of("admin"));

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("act1")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("act1"));

        service.createActionType(ONT, req);
        verify(objectTypeService).getObjectType(ONT, "user");
        verify(propertyService).incrementRefCount(ONT, "prop1");
        verify(repository).save(entity);
    }

    @Test
    void create_success_linkType() {
        var req = new CreateActionTypeRequest("act1", "MyAction", null, TargetType.LINK_TYPE,
                "lt1", null, null, null, null);
        var entity = entity("act1");
        entity.setTargetType(TargetType.LINK_TYPE);
        entity.setTargetId("lt1");

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("act1")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("act1"));

        service.createActionType(ONT, req);
        verify(linkTypeService).getLinkType(ONT, "lt1");
    }

    @Test
    void create_duplicateId_throws() {
        var req = new CreateActionTypeRequest("act1", "Name", null, TargetType.OBJECT_TYPE, "target", null, null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("act1")).thenReturn(true);
        assertThrows(DuplicateActionTypeException.class, () -> service.createActionType(ONT, req));
    }

    @Test
    void create_nonexistentTarget_throws() {
        var req = new CreateActionTypeRequest("act1", "Name", null, TargetType.OBJECT_TYPE, "bad", null, null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("act1")).thenReturn(false);
        when(objectTypeService.getObjectType(ONT, "bad")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.createActionType(ONT, req));
    }

    @Test
    void create_nonexistentPropertyInParameter_throws() {
        var param = new ActionParameter("input", "badProp", null, null);
        var req = new CreateActionTypeRequest("act1", "Name", null, TargetType.OBJECT_TYPE,
                "target", List.of(param), null, null, null);

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("act1")).thenReturn(false);
        when(propertyService.getProperty(ONT, "badProp")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.createActionType(ONT, req));
        verify(propertyService, never()).incrementRefCount(any(), any());
    }

    @Test
    void create_duplicateParameterName_throws() {
        var params = List.of(
                new ActionParameter("input", "prop1", null, null),
                new ActionParameter("input", "prop2", null, null));
        var req = new CreateActionTypeRequest("act1", "Name", null, TargetType.OBJECT_TYPE,
                "target", params, null, null, null);

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("act1")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.createActionType(ONT, req));
    }

    @Test
    void create_missingParameterName_throws() {
        var param = new ActionParameter("", "prop1", null, null);
        var req = new CreateActionTypeRequest("act1", "Name", null, TargetType.OBJECT_TYPE,
                "target", List.of(param), null, null, null);

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("act1")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.createActionType(ONT, req));
    }

    // ---- get ----

    @Test
    void get_found() {
        when(repository.findById("act1")).thenReturn(Optional.of(entity("act1")));
        when(mapper.toResponse(any())).thenReturn(response("act1"));
        var result = service.getActionType(ONT, "act1");
        assertEquals("act1", result.id());
    }

    @Test
    void get_notFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(ActionTypeNotFoundException.class, () -> service.getActionType(ONT, "nonexistent"));
    }

    // ---- update ----

    @Test
    void update_syncsParameterRefs() {
        var oldParam = new ActionParameter("input", "prop1", null, null);
        var newParam = new ActionParameter("output", "prop2", null, null);
        var entity = entity("act1");
        entity.setParameters(List.of(oldParam));

        var req = new UpdateActionTypeRequest("Updated", null, null, null, List.of(newParam), null, null, null);

        when(repository.findById("act1")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("act1"));

        service.updateActionType(ONT, "act1", req);
        verify(propertyService).incrementRefCount(ONT, "prop2");
        verify(propertyService).decrementRefCount(ONT, "prop1");
    }

    @Test
    void update_nonexistentTarget_throws() {
        var entity = entity("act1");
        var req = new UpdateActionTypeRequest("Updated", null, TargetType.LINK_TYPE, "badLink", null, null, null, null);

        when(repository.findById("act1")).thenReturn(Optional.of(entity));
        when(linkTypeService.getLinkType(ONT, "badLink")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.updateActionType(ONT, "act1", req));
    }

    // ---- delete ----

    @Test
    void delete_decrementsParameterRefs() {
        var entity = entity("act1");
        entity.setParameters(List.of(new ActionParameter("input", "prop1", null, null)));
        when(repository.findById("act1")).thenReturn(Optional.of(entity));

        service.deleteActionType(ONT, "act1");
        verify(propertyService).decrementRefCount(ONT, "prop1");
        verify(repository).delete(entity);
    }

    @Test
    void delete_notFound_throws() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(ActionTypeNotFoundException.class, () -> service.deleteActionType(ONT, "nonexistent"));
    }

    // ---- list ----

    @Test
    void list_withTargetType() {
        var page = new PageImpl<>(List.of(entity("act1")), PageRequest.of(0, 20), 1);
        when(repository.findByOntologyIdAndTargetType(eq(ONT), eq(TargetType.OBJECT_TYPE), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("act1"));

        var result = service.listActionTypes(ONT, "OBJECT_TYPE", null, 0, 20);
        assertEquals(1, result.totalElements());
    }

    @Test
    void list_withTargetId() {
        var page = new PageImpl<>(List.of(entity("act1")), PageRequest.of(0, 20), 1);
        when(repository.findByOntologyIdAndTargetId(eq(ONT), eq("user"), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("act1"));

        var result = service.listActionTypes(ONT, null, "user", 0, 20);
        assertEquals(1, result.totalElements());
    }

    @Test
    void list_all() {
        var page = new PageImpl<>(List.of(entity("a"), entity("b")), PageRequest.of(0, 20), 2);
        when(repository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("x"));

        var result = service.listActionTypes(ONT, null, null, 0, 20);
        assertEquals(2, result.totalElements());
    }
}
