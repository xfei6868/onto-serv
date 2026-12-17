package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.LinkType;
import com.ontoserv.enums.Cardinality;
import com.ontoserv.enums.Semantic;
import com.ontoserv.exception.DuplicateLinkTypeException;
import com.ontoserv.exception.LinkTypeNotFoundException;
import com.ontoserv.mapper.LinkTypeMapper;
import com.ontoserv.repository.LinkTypeRepository;
import com.ontoserv.repository.OntologyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LinkTypeServiceTest {

    private static final String ONT = "test-ontology";

    @Mock
    private LinkTypeRepository repository;

    @Mock
    private ObjectTypeService objectTypeService;

    @Mock
    private PropertyService propertyService;

    @Mock
    private LinkTypeMapper mapper;

    @Mock
    private OntologyRepository ontologyRepository;

    @InjectMocks
    private LinkTypeServiceImpl service;

    private static LinkType entity(String id) {
        var lt = new LinkType();
        lt.setId(id);
        lt.setOntologyId(ONT);
        lt.setName("Link-" + id);
        lt.setSourceObjectTypeId("source");
        lt.setTargetObjectTypeId("target");
        lt.setCardinality(Cardinality.ONE_TO_MANY);
        lt.setBidirectional(true);
        lt.setSemantic(Semantic.NONE);
        lt.setPropertyBindings(List.of());
        return lt;
    }

    private static LinkTypeResponse response(String id) {
        return new LinkTypeResponse(id, "Link-" + id, "source", "target",
                Cardinality.ONE_TO_MANY, null, true, Semantic.NONE, List.of(), Instant.now(), Instant.now());
    }

    // ---- create ----

    @Test
    void create_success() {
        var binding = new PropertyBinding("prop1", null, null, null);
        var req = new CreateLinkTypeRequest("lt1", "Link1", "source", "target",
                Cardinality.ONE_TO_ONE, "rev", true, Semantic.COMPOSITION, List.of(binding));
        var entity = entity("lt1");
        entity.setPropertyBindings(List.of(binding));

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("lt1"));

        service.createLinkType(ONT, req);
        verify(propertyService).incrementRefCount(ONT, "prop1");
        verify(repository).save(entity);
    }

    @Test
    void create_duplicateId_throws() {
        var req = new CreateLinkTypeRequest("lt1", "Link1", "source", "target",
                null, null, null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(true);
        assertThrows(DuplicateLinkTypeException.class, () -> service.createLinkType(ONT, req));
    }

    @Test
    void create_sameSourceTarget_throws() {
        var req = new CreateLinkTypeRequest("lt1", "Link1", "same", "same",
                null, null, null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.createLinkType(ONT, req));
    }

    @Test
    void create_nonexistentSourceObjectType_throws() {
        var req = new CreateLinkTypeRequest("lt1", "Link1", "nosrc", "target",
                null, null, null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(false);
        when(objectTypeService.getObjectType(ONT, "nosrc")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.createLinkType(ONT, req));
    }

    @Test
    void create_nonexistentTargetObjectType_throws() {
        var req = new CreateLinkTypeRequest("lt1", "Link1", "source", "notgt",
                null, null, null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(false);
        when(objectTypeService.getObjectType(ONT, "source"))
                .thenReturn(new ObjectTypeResponse("source", "Source", null, null,
                        List.of(), List.of(), null, null, List.of(), null, null));
        when(objectTypeService.getObjectType(ONT, "notgt")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.createLinkType(ONT, req));
    }

    @Test
    void create_nonexistentPropertyInBinding_throws() {
        var binding = new PropertyBinding("badProp", null, null, null);
        var req = new CreateLinkTypeRequest("lt1", "Link1", "source", "target",
                null, null, null, null, List.of(binding));
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(false);
        when(propertyService.getProperty(ONT, "badProp")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.createLinkType(ONT, req));
        verify(propertyService, never()).incrementRefCount(any(), any());
    }

    @Test
    void create_withLocalField_onlySavesWithoutPropertyRefs() {
        var binding = new PropertyBinding(null, "weight", "Weight", com.ontoserv.enums.DataType.INT, null, null, null, null);
        var req = new CreateLinkTypeRequest("lt1", "Link1", "source", "target",
                null, null, null, null, List.of(binding));
        var entity = entity("lt1");
        entity.setPropertyBindings(List.of(binding));

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("lt1"));

        service.createLinkType(ONT, req);

        verifyNoInteractions(propertyService);
        verify(repository).save(entity);
    }

    @Test
    void create_duplicateReverseName_throws() {
        var req = new CreateLinkTypeRequest("lt1", "Link1", "source", "target",
                null, "dupRev", null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("lt1")).thenReturn(false);
        when(repository.existsBySourceObjectTypeIdAndTargetObjectTypeIdAndReverseName(
                "source", "target", "dupRev")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.createLinkType(ONT, req));
    }

    // ---- get ----

    @Test
    void get_found() {
        when(repository.findById("lt1")).thenReturn(Optional.of(entity("lt1")));
        when(mapper.toResponse(any())).thenReturn(response("lt1"));
        var result = service.getLinkType(ONT, "lt1");
        assertEquals("lt1", result.id());
    }

    @Test
    void get_notFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(LinkTypeNotFoundException.class, () -> service.getLinkType(ONT, "nonexistent"));
    }

    // ---- update ----

    @Test
    void update_syncsPropertyRefs() {
        var oldBinding = new PropertyBinding("prop1", null, null, null);
        var newBinding = new PropertyBinding("prop2", null, null, null);
        var entity = entity("lt1");
        entity.setPropertyBindings(List.of(oldBinding));

        var req = new UpdateLinkTypeRequest("Updated", Cardinality.MANY_TO_MANY, "rev2",
                false, Semantic.AGGREGATION, List.of(newBinding));

        when(repository.findById("lt1")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("lt1"));

        service.updateLinkType(ONT, "lt1", req);
        verify(propertyService).incrementRefCount(ONT, "prop2");
        verify(propertyService).decrementRefCount(ONT, "prop1");
    }

    @Test
    void update_fromSharedToLocal_decrementsOnlySharedRef() {
        var oldBinding = new PropertyBinding("prop1", null, null, null);
        var localBinding = new PropertyBinding("", "weight", "Weight", com.ontoserv.enums.DataType.INT, null, null, null, null);
        var entity = entity("lt1");
        entity.setPropertyBindings(List.of(oldBinding));

        var req = new UpdateLinkTypeRequest("Updated", null, null, null, null, List.of(localBinding));

        when(repository.findById("lt1")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("lt1"));

        service.updateLinkType(ONT, "lt1", req);

        verify(propertyService).decrementRefCount(ONT, "prop1");
        verify(propertyService, never()).incrementRefCount(eq(ONT), any());
    }

    @Test
    void update_reverseNameDuplicate_throws() {
        var entity = entity("lt1");
        var req = new UpdateLinkTypeRequest("Updated", null, "dupRev", null, null, null);

        when(repository.findById("lt1")).thenReturn(Optional.of(entity));
        when(repository.existsBySourceObjectTypeIdAndTargetObjectTypeIdAndReverseName(
                "source", "target", "dupRev")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.updateLinkType(ONT, "lt1", req));
    }

    @Test
    void update_nonexistentPropertyInBinding_throws() {
        var entity = entity("lt1");
        var badBinding = new PropertyBinding("badProp", null, null, null);
        var req = new UpdateLinkTypeRequest("Updated", null, null, null, null, List.of(badBinding));

        when(repository.findById("lt1")).thenReturn(Optional.of(entity));
        when(propertyService.getProperty(ONT, "badProp")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.updateLinkType(ONT, "lt1", req));
    }

    // ---- delete ----

    @Test
    void delete_decrementsPropertyRefs() {
        var entity = entity("lt1");
        entity.setPropertyBindings(List.of(new PropertyBinding("prop1", null, null, null)));
        when(repository.findById("lt1")).thenReturn(Optional.of(entity));

        service.deleteLinkType(ONT, "lt1");
        verify(propertyService).decrementRefCount(ONT, "prop1");
        verify(repository).delete(entity);
    }

    @Test
    void delete_notFound_throws() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(LinkTypeNotFoundException.class, () -> service.deleteLinkType(ONT, "nonexistent"));
    }

    // ---- list ----

    @Test
    void list_withSourceFilter() {
        var page = new PageImpl<>(List.of(entity("lt1")), PageRequest.of(0, 20), 1);
        when(repository.findByOntologyIdAndSourceObjectTypeId(eq(ONT), eq("source"), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("lt1"));

        var result = service.listLinkTypes(ONT, "source", null, 0, 20);
        assertEquals(1, result.totalElements());
        verify(repository).findByOntologyIdAndSourceObjectTypeId(eq(ONT), eq("source"), any(Pageable.class));
    }

    @Test
    void list_withTargetFilter() {
        var page = new PageImpl<>(List.of(entity("lt1")), PageRequest.of(0, 20), 1);
        when(repository.findByOntologyIdAndTargetObjectTypeId(eq(ONT), eq("target"), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("lt1"));

        var result = service.listLinkTypes(ONT, null, "target", 0, 20);
        assertEquals(1, result.totalElements());
        verify(repository).findByOntologyIdAndTargetObjectTypeId(eq(ONT), eq("target"), any(Pageable.class));
    }

    @Test
    void list_all() {
        var page = new PageImpl<>(List.of(entity("a"), entity("b")), PageRequest.of(0, 20), 2);
        when(repository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("x"));

        var result = service.listLinkTypes(ONT, null, null, 0, 20);
        assertEquals(2, result.totalElements());
    }
}
