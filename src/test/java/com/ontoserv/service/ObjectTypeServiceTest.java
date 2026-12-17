package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.ActionType;
import com.ontoserv.entity.LinkType;
import com.ontoserv.entity.ObjectType;
import com.ontoserv.enums.TargetType;
import com.ontoserv.exception.DuplicateObjectTypeException;
import com.ontoserv.exception.ObjectTypeNotFoundException;
import com.ontoserv.exception.ObjectTypeReferencedException;
import com.ontoserv.mapper.ActionTypeMapper;
import com.ontoserv.mapper.LinkTypeMapper;
import com.ontoserv.mapper.ObjectTypeMapper;
import com.ontoserv.repository.ActionTypeRepository;
import com.ontoserv.repository.LinkTypeRepository;
import com.ontoserv.repository.ObjectTypeRepository;
import com.ontoserv.repository.OntologyRepository;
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
class ObjectTypeServiceTest {

    private static final String ONT = "test-ontology";

    @Mock
    private ObjectTypeRepository repository;

    @Mock
    private LinkTypeRepository linkTypeRepository;

    @Mock
    private ActionTypeRepository actionTypeRepository;

    @Mock
    private PropertyService propertyService;

    @Mock
    private InterfaceService interfaceService;

    @Mock
    private ObjectTypeMapper mapper;

    @Mock
    private LinkTypeMapper linkTypeMapper;

    @Mock
    private ActionTypeMapper actionTypeMapper;

    @Mock
    private OntologyRepository ontologyRepository;

    @InjectMocks
    private ObjectTypeServiceImpl service;

    private static ObjectType entity(String id) {
        var ot = new ObjectType();
        ot.setId(id);
        ot.setOntologyId(ONT);
        ot.setDisplayName("Name-" + id);
        ot.setPropertyBindings(List.of());
        return ot;
    }

    private static ObjectTypeResponse response(String id) {
        return new ObjectTypeResponse(id, "Name-" + id, null, null, List.of(), List.of(), null, null, List.of(), null, null);
    }

    // ---- create ----

    @Test
    void create_success() {
        var binding = new PropertyBinding("prop1", true, null, false);
        var req = new CreateObjectTypeRequest("user", "User", null, null, List.of(binding), List.of(), "prop1", "core", List.of("crm"));
        var entity = entity("user");
        entity.setPropertyBindings(List.of(binding));
        entity.setNamespace("core");
        entity.setTags(List.of("crm"));

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("user")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("user"));

        service.createObjectType(ONT, req);
        verify(propertyService).incrementRefCount(ONT, "prop1");
        verify(repository).save(entity);
    }

    @Test
    void create_duplicateId_throws() {
        var req = new CreateObjectTypeRequest("user", "User", null, null, List.of(), List.of(), null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("user")).thenReturn(true);
        assertThrows(DuplicateObjectTypeException.class, () -> service.createObjectType(ONT, req));
    }

    @Test
    void create_nonexistentProperty_throws() {
        var binding = new PropertyBinding("nonexistent", null, null, null);
        var req = new CreateObjectTypeRequest("user", "User", null, null, List.of(binding), List.of(), null, null, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("user")).thenReturn(false);
        when(propertyService.getProperty(ONT, "nonexistent")).thenThrow(new RuntimeException("not found"));

        assertThrows(IllegalArgumentException.class, () -> service.createObjectType(ONT, req));
        verify(propertyService, never()).incrementRefCount(any(), any());
    }

    @Test
    void create_withLocalField_onlySavesWithoutPropertyRefs() {
        var binding = new PropertyBinding(null, "age", "Age", com.ontoserv.enums.DataType.INT, null, null, null, null);
        var req = new CreateObjectTypeRequest("user", "User", null, null, List.of(binding), List.of(), null, null, null);
        var entity = entity("user");
        entity.setPropertyBindings(List.of(binding));

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("user")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("user"));

        service.createObjectType(ONT, req);

        verifyNoInteractions(propertyService);
        verify(repository).save(entity);
    }

    // ---- interface contract validation ----

    @Test
    void create_withInterface_contractSatisfied() {
        var binding = new PropertyBinding("email", null, null, null);
        var req = new CreateObjectTypeRequest("user", "User", null, null,
                List.of(binding), List.of("iface1"), null, null, null);
        var entity = entity("user");
        entity.setPropertyBindings(List.of(binding));
        entity.setImplementedInterfaceIds(List.of("iface1"));

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("user")).thenReturn(false);
        when(mapper.toEntity(req, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("user"));
        when(interfaceService.getExpandedRequiredPropertyIds(ONT, "iface1")).thenReturn(List.of("email"));

        service.createObjectType(ONT, req);
        verify(interfaceService).incrementRefCount(ONT, "iface1");
    }

    @Test
    void create_withInterface_contractViolated_throws() {
        var binding = new PropertyBinding("name", null, null, null);
        var req = new CreateObjectTypeRequest("user", "User", null, null,
                List.of(binding), List.of("iface1"), null, null, null);

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("user")).thenReturn(false);
        when(interfaceService.getExpandedRequiredPropertyIds(ONT, "iface1")).thenReturn(List.of("email", "phone"));

        assertThrows(IllegalArgumentException.class, () -> service.createObjectType(ONT, req));
    }

    // ---- get/set interfaces ----

    @Test
    void getInterfaces_returnsStatus() {
        var entity = entity("user");
        entity.setImplementedInterfaceIds(List.of("iface1"));
        entity.setPropertyBindings(List.of(new PropertyBinding("email", null, null, null)));

        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(interfaceService.getInterface(ONT, "iface1")).thenReturn(
                new InterfaceResponse("iface1", "MyIface", null, null, List.of("email"), List.of("email"), null, 0, null, null));

        var result = service.getInterfacesOfObjectType(ONT, "user");
        assertEquals(1, result.size());
        assertTrue(result.get(0).compliant());
        assertTrue(result.get(0).missingPropertyIds().isEmpty());
    }

    @Test
    void getInterfaces_noncompliant() {
        var entity = entity("user");
        entity.setImplementedInterfaceIds(List.of("iface1"));
        entity.setPropertyBindings(List.of(new PropertyBinding("name", null, null, null)));

        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(interfaceService.getInterface(ONT, "iface1")).thenReturn(
                new InterfaceResponse("iface1", "MyIface", null, null, List.of("email"), List.of("email"), null, 0, null, null));

        var result = service.getInterfacesOfObjectType(ONT, "user");
        assertFalse(result.get(0).compliant());
        assertEquals(List.of("email"), result.get(0).missingPropertyIds());
    }

    @Test
    void setInterfaces_success() {
        var entity = entity("user");
        entity.setPropertyBindings(List.of(new PropertyBinding("email", null, null, null)));

        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(interfaceService.getExpandedRequiredPropertyIds(ONT, "iface1")).thenReturn(List.of("email"));
        when(interfaceService.getInterface(ONT, "iface1")).thenReturn(
                new InterfaceResponse("iface1", "Iface1", null, null, List.of("email"), List.of("email"), null, 0, null, null));

        var result = service.setInterfacesOfObjectType(ONT, "user", List.of("iface1"));
        assertEquals(1, result.size());
        assertTrue(result.get(0).compliant());
        verify(interfaceService).incrementRefCount(ONT, "iface1");
    }

    @Test
    void setInterfaces_removesOldInterfaceRef() {
        var entity = entity("user");
        entity.setImplementedInterfaceIds(List.of("oldIface"));
        entity.setPropertyBindings(List.of(new PropertyBinding("email", null, null, null)));

        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(interfaceService.getExpandedRequiredPropertyIds(ONT, "newIface")).thenReturn(List.of("email"));
        when(interfaceService.getInterface(ONT, "newIface")).thenReturn(
                new InterfaceResponse("newIface", "New", null, null, List.of("email"), List.of("email"), null, 0, null, null));

        service.setInterfacesOfObjectType(ONT, "user", List.of("newIface"));
        verify(interfaceService).incrementRefCount(ONT, "newIface");
        verify(interfaceService).decrementRefCount(ONT, "oldIface");
    }

    // ---- get ----

    @Test
    void get_found() {
        when(repository.findById("user")).thenReturn(Optional.of(entity("user")));
        when(mapper.toResponse(any())).thenReturn(response("user"));
        var result = service.getObjectType(ONT, "user");
        assertEquals("user", result.id());
    }

    @Test
    void get_notFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(ObjectTypeNotFoundException.class, () -> service.getObjectType(ONT, "nonexistent"));
    }

    // ---- update ----

    @Test
    void update_syncsPropertyRefs() {
        var oldBinding = new PropertyBinding("prop1", null, null, null);
        var newBinding = new PropertyBinding("prop2", null, null, null);
        var entity = entity("user");
        entity.setPropertyBindings(List.of(oldBinding));

        var req = new UpdateObjectTypeRequest("User", null, null, List.of(newBinding), List.of(), null, null, null);

        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("user"));

        service.updateObjectType(ONT, "user", req);
        verify(propertyService).incrementRefCount(ONT, "prop2");
        verify(propertyService).decrementRefCount(ONT, "prop1");
    }

    @Test
    void update_fromSharedToLocal_decrementsOnlySharedRef() {
        var oldBinding = new PropertyBinding("prop1", null, null, null);
        var localBinding = new PropertyBinding("", "age", "Age", com.ontoserv.enums.DataType.INT, null, null, null, null);
        var entity = entity("user");
        entity.setPropertyBindings(List.of(oldBinding));

        var req = new UpdateObjectTypeRequest("User", null, null, List.of(localBinding), List.of(), null, null, null);

        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response("user"));

        service.updateObjectType(ONT, "user", req);

        verify(propertyService).decrementRefCount(ONT, "prop1");
        verify(propertyService, never()).incrementRefCount(eq(ONT), any());
    }

    @Test
    void update_renamesEnglishId_andUpdatesReferences() {
        var entity = entity("user");
        entity.setPropertyBindings(List.of());
        entity.setImplementedInterfaceIds(List.of());

        var req = new UpdateObjectTypeRequest("customer", "User", null, null, null, List.of(), List.of(), null, null, null, null, null);

        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(repository.existsById("customer")).thenReturn(false);
        when(repository.findByOntologyIdAndDisplayName(ONT, "User")).thenReturn(List.of(entity));
        when(repository.save(any(ObjectType.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponse(any())).thenAnswer(invocation -> response(((ObjectType) invocation.getArgument(0)).getId()));
        when(linkTypeRepository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(actionTypeRepository.findByOntologyIdAndTargetTypeAndTargetId(eq(ONT), eq(TargetType.OBJECT_TYPE), eq("user"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        var result = service.updateObjectType(ONT, "user", req);

        assertEquals("customer", result.id());
        verify(repository).deleteById("user");
    }

    // ---- delete ----

    @Test
    void delete_decrementsPropertyAndInterfaceRefs() {
        var entity = entity("user");
        entity.setPropertyBindings(List.of(new PropertyBinding("prop1", null, null, null)));
        entity.setImplementedInterfaceIds(List.of("iface1"));
        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(linkTypeRepository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(actionTypeRepository.findByOntologyIdAndTargetTypeAndTargetId(eq(ONT), eq(TargetType.OBJECT_TYPE), eq("user"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.deleteObjectType(ONT, "user");
        verify(propertyService).decrementRefCount(ONT, "prop1");
        verify(interfaceService).decrementRefCount(ONT, "iface1");
        verify(repository).delete(entity);
    }

    @Test
    void delete_referencedByLinkType_throws() {
        var entity = entity("user");
        when(repository.findById("user")).thenReturn(Optional.of(entity));
        var refLink = new LinkType();
        refLink.setId("lt1");
        refLink.setSourceObjectTypeId("user");
        refLink.setTargetObjectTypeId("other");
        when(linkTypeRepository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(refLink)));
        when(actionTypeRepository.findByOntologyIdAndTargetTypeAndTargetId(eq(ONT), eq(TargetType.OBJECT_TYPE), eq("user"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        assertThrows(ObjectTypeReferencedException.class, () -> service.deleteObjectType(ONT, "user"));
        verify(repository, never()).delete(any());
    }

    @Test
    void delete_referencedByActionType_throws() {
        var entity = entity("user");
        when(repository.findById("user")).thenReturn(Optional.of(entity));
        when(linkTypeRepository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        var refAction = new ActionType();
        refAction.setId("act1");
        refAction.setTargetType(TargetType.OBJECT_TYPE);
        refAction.setTargetId("user");
        when(actionTypeRepository.findByOntologyIdAndTargetTypeAndTargetId(eq(ONT), eq(TargetType.OBJECT_TYPE), eq("user"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(refAction)));

        assertThrows(ObjectTypeReferencedException.class, () -> service.deleteObjectType(ONT, "user"));
        verify(repository, never()).delete(any());
    }

    // ---- list ----

    @Test
    void list_withNamespace() {
        var page = new PageImpl<>(List.of(entity("user")), PageRequest.of(0, 20), 1);
        when(repository.findByOntologyIdAndNamespace(eq(ONT), eq("core"), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("user"));

        var result = service.listObjectTypes(ONT, "core", null, 0, 20);
        assertEquals(1, result.totalElements());
    }

    @Test
    void list_all() {
        var page = new PageImpl<>(List.of(entity("a"), entity("b")), PageRequest.of(0, 20), 2);
        when(repository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(response("x"));

        var result = service.listObjectTypes(ONT, null, null, 0, 20);
        assertEquals(2, result.totalElements());
    }
}
