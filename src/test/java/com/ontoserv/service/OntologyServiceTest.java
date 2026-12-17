package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.*;
import com.ontoserv.enums.*;
import com.ontoserv.mapper.ActionTypeMapper;
import com.ontoserv.mapper.LinkTypeMapper;
import com.ontoserv.mapper.ObjectTypeMapper;
import com.ontoserv.repository.*;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OntologyServiceTest {

    private static final String ONT = "test-ontology";

    @Mock
    private ObjectTypeRepository objectTypeRepository;
    @Mock
    private LinkTypeRepository linkTypeRepository;
    @Mock
    private ActionTypeRepository actionTypeRepository;
    @Mock
    private PropertyRepository propertyRepository;
    @Mock
    private InterfaceRepository interfaceRepository;
    @Mock
    private OntologyRepository ontologyRepository;
    @Mock
    private OntologySnapshotRepository ontologySnapshotRepository;
    @Mock
    private ObjectTypeMapper objectTypeMapper;
    @Mock
    private LinkTypeMapper linkTypeMapper;
    @Mock
    private ActionTypeMapper actionTypeMapper;
    @Mock
    private PropertyService propertyService;
    @Mock
    private InterfaceService interfaceService;
    @Mock
    private ObjectTypeService objectTypeService;
    @Mock
    private LinkTypeService linkTypeService;
    @Mock
    private ActionTypeService actionTypeService;

    @InjectMocks
    private OntologyServiceImpl service;

    private static ObjectTypeResponse otResponse(String id) {
        return new ObjectTypeResponse(id, "OT-" + id, null, null, List.of(), List.of(), null, "core", null, null, null);
    }

    private static LinkTypeResponse ltResponse(String id) {
        return new LinkTypeResponse(id, "LT-" + id, "src", "tgt", Cardinality.ONE_TO_MANY, null, true, Semantic.NONE, List.of(), Instant.now(), Instant.now());
    }

    private static ActionTypeResponse atResponse(String id) {
        return new ActionTypeResponse(id, "AT-" + id, null, TargetType.OBJECT_TYPE, "user", List.of(), null, null, List.of(), Instant.now(), Instant.now());
    }

    // ---- graph ----

    @Test
    void createOntology_savesOntology() {
        var request = new CreateOntologyRequest("sales", "Sales", "Sales domain");
        when(ontologyRepository.existsById("sales")).thenReturn(false);
        when(ontologyRepository.save(any(Ontology.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.createOntology(request);

        assertEquals("sales", result.id());
        assertEquals("Sales", result.name());
        verify(ontologyRepository).save(any(Ontology.class));
    }

    @Test
    void createOntology_duplicateThrows() {
        when(ontologyRepository.existsById("sales")).thenReturn(true);

        assertThrows(com.ontoserv.exception.DuplicateOntologyException.class,
                () -> service.createOntology(new CreateOntologyRequest("sales", "Sales", null)));
    }

    @Test
    void listOntologies_ordersByRepositoryResult() {
        when(ontologyRepository.findAllByOrderByNameAsc()).thenReturn(List.of(
                new Ontology("core", "Core", null),
                new Ontology("sales", "Sales", "Sales domain")));

        var result = service.listOntologies();

        assertEquals(List.of("core", "sales"), result.stream().map(OntologyResponse::id).toList());
    }

    @Test
    void updateOntology_updatesNameAndDescription() {
        var ontology = new Ontology("sales", "Old", null);
        when(ontologyRepository.findById("sales")).thenReturn(Optional.of(ontology));
        when(ontologyRepository.save(ontology)).thenReturn(ontology);

        var result = service.updateOntology("sales", new UpdateOntologyRequest("Sales", "Updated"));

        assertEquals("Sales", result.name());
        assertEquals("Updated", result.description());
    }

    @Test
    void deleteOntology_deletesDefinitionsBeforeOntology() {
        var ontology = new Ontology("sales", "Sales", null);
        when(ontologyRepository.findById("sales")).thenReturn(Optional.of(ontology));
        when(actionTypeRepository.findByOntologyId("sales")).thenReturn(List.of());
        when(linkTypeRepository.findByOntologyId("sales")).thenReturn(List.of());
        when(objectTypeRepository.findByOntologyId("sales")).thenReturn(List.of());
        when(interfaceRepository.findByOntologyId("sales")).thenReturn(List.of());
        when(propertyRepository.findByOntologyId("sales")).thenReturn(List.of());
        when(ontologySnapshotRepository.findByOntologyIdOrderByCreatedAtDesc("sales")).thenReturn(List.of());

        service.deleteOntology("sales");

        verify(ontologyRepository).delete(ontology);
    }

    @Test
    void getGraph_all() {
        var ot = ot("user");
        var lt = lt("lt1", "user", "team");
        var at = at("act1", TargetType.OBJECT_TYPE, "user");

        when(objectTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(ot));
        when(linkTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(lt));
        when(actionTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(at));
        when(objectTypeMapper.toResponse(ot)).thenReturn(otResponse("user"));
        when(linkTypeMapper.toResponse(lt)).thenReturn(ltResponse("lt1"));
        when(actionTypeMapper.toResponse(at)).thenReturn(atResponse("act1"));

        var result = service.getGraph(ONT, null, null);
        assertEquals(1, result.objectTypes().size());
        assertEquals(1, result.linkTypes().size());
        assertEquals(1, result.actionTypes().size());
    }

    @Test
    void getGraph_withNamespace() {
        var ot = ot("user");
        ot.setNamespace("core");

        when(objectTypeRepository.findByOntologyIdAndNamespace(eq(ONT), eq("core"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ot)));
        when(linkTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(actionTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(objectTypeMapper.toResponse(ot)).thenReturn(otResponse("user"));

        var result = service.getGraph(ONT, "core", null);
        assertEquals(1, result.objectTypes().size());
    }

    @Test
    void getGraph_withTags() {
        var ot = ot("user");
        ot.setTags(List.of("crm"));

        when(objectTypeRepository.findByOntologyIdAndTagsContaining(eq(ONT), anyString(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ot)));
        when(linkTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(actionTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(objectTypeMapper.toResponse(ot)).thenReturn(otResponse("user"));

        var result = service.getGraph(ONT, null, "crm");
        assertEquals(1, result.objectTypes().size());
    }

    // ---- search ----

    @Test
    void search_allTypes() {
        var ot = ot("user");
        ot.setDisplayName("User");
        var lt = lt("lt1", "user", "team");
        lt.setName("UserMembership");
        var at = at("act1", TargetType.OBJECT_TYPE, "user");
        at.setName("CreateUser");

        when(objectTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(ot));
        when(linkTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(lt));
        when(actionTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(at));

        var result = service.search(ONT, "user", null);
        assertEquals(3, result.results().size());
        assertTrue(result.results().stream().anyMatch(r -> r.type().equals("OBJECT_TYPE") && r.id().equals("user")));
        assertTrue(result.results().stream().anyMatch(r -> r.type().equals("LINK_TYPE")));
        assertTrue(result.results().stream().anyMatch(r -> r.type().equals("ACTION_TYPE")));
    }

    @Test
    void search_filterByType() {
        when(objectTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());

        var result = service.search(ONT, "test", "object_type");
        assertNotNull(result.results());
        verify(objectTypeRepository).findByOntologyId(ONT);
        verify(linkTypeRepository, never()).findByOntologyId(anyString());
        verify(actionTypeRepository, never()).findByOntologyId(anyString());
    }

    @Test
    void search_emptyKeyword() {
        var result = service.search(ONT, "", null);
        assertTrue(result.results().isEmpty());
        verifyNoInteractions(objectTypeRepository);
    }

    @Test
    void search_nullKeyword() {
        var result = service.search(ONT, null, null);
        assertTrue(result.results().isEmpty());
    }

    // ---- subgraph ----

    @Test
    void getSubgraph_depth1() {
        var user = ot("user");
        var team = ot("team");
        var lt1 = lt("lt1", "user", "team");
        var act1 = at("act1", TargetType.OBJECT_TYPE, "user");

        when(objectTypeRepository.findById("user")).thenReturn(Optional.of(user));
        when(objectTypeRepository.findById("team")).thenReturn(Optional.of(team));
        when(linkTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(lt1));
        when(actionTypeRepository.findByOntologyIdAndTargetTypeAndTargetId(eq(ONT), eq(TargetType.OBJECT_TYPE), eq("user"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(act1)));
        when(objectTypeMapper.toResponse(user)).thenReturn(otResponse("user"));
        when(objectTypeMapper.toResponse(team)).thenReturn(otResponse("team"));
        when(linkTypeMapper.toResponse(lt1)).thenReturn(ltResponse("lt1"));
        when(actionTypeMapper.toResponse(act1)).thenReturn(atResponse("act1"));
        when(linkTypeRepository.findById("lt1")).thenReturn(Optional.of(lt1));
        when(actionTypeRepository.findById("act1")).thenReturn(Optional.of(act1));

        var result = service.getSubgraph(ONT, "user", 1);
        assertEquals(2, result.objectTypes().size());
        assertEquals(1, result.linkTypes().size());
        assertEquals(1, result.actionTypes().size());
    }

    @Test
    void getSubgraph_depth0_onlySeed() {
        var user = ot("user");

        when(objectTypeRepository.findById("user")).thenReturn(Optional.of(user));
        when(objectTypeMapper.toResponse(user)).thenReturn(otResponse("user"));

        var result = service.getSubgraph(ONT, "user", 0);
        assertEquals(1, result.objectTypes().size());
        assertEquals(0, result.linkTypes().size());
        assertEquals(0, result.actionTypes().size());
    }

    // ---- export ----

    @Test
    void exportOntology_returnsAllEntities() {
        var prop = new Property("p1", "Name", DataType.STRING, Map.of(), ONT);
        var iface = new InterfaceDef("if1", "Named", null, null, List.of("p1"), ONT);
        var ot = ot("user");
        var lt = lt("lt1", "user", "team");
        var at = at("act1", TargetType.OBJECT_TYPE, "user");

        when(propertyRepository.findByOntologyId(ONT)).thenReturn(List.of(prop));
        when(interfaceRepository.findByOntologyId(ONT)).thenReturn(List.of(iface));
        when(objectTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(ot));
        when(linkTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(lt));
        when(actionTypeRepository.findByOntologyId(ONT)).thenReturn(List.of(at));

        var result = service.exportOntology(ONT);
        assertEquals(1, result.getProperties().size());
        assertEquals("p1", result.getProperties().get(0).id());
        assertEquals(1, result.getInterfaces().size());
        assertEquals(1, result.getObjectTypes().size());
        assertEquals(1, result.getLinkTypes().size());
        assertEquals(1, result.getActionTypes().size());
    }

    @Test
    void exportOntology_emptyDatabase() {
        when(propertyRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(interfaceRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(objectTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(linkTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());
        when(actionTypeRepository.findByOntologyId(ONT)).thenReturn(List.of());

        var result = service.exportOntology(ONT);
        assertTrue(result.getProperties().isEmpty());
        assertTrue(result.getInterfaces().isEmpty());
        assertTrue(result.getObjectTypes().isEmpty());
        assertTrue(result.getLinkTypes().isEmpty());
        assertTrue(result.getActionTypes().isEmpty());
    }

    // ---- import ----

    @Test
    void importOntology_merge_createsMissing() {
        var data = new OntologyExport();
        data.setProperties(List.of(
                new CreatePropertyRequest("p1", "Name", DataType.STRING, null)));
        data.setInterfaces(List.of(
                new CreateInterfaceRequest("if1", "Named", null, null, List.of("p1"))));
        data.setObjectTypes(List.of(
                new CreateObjectTypeRequest("user", "User", null, null, List.of(), List.of(), null, "core", List.of())));
        data.setLinkTypes(List.of(
                new CreateLinkTypeRequest("lt1", "MemberOf", "user", "team", Cardinality.ONE_TO_MANY, null, true, Semantic.NONE, List.of())));
        data.setActionTypes(List.of(
                new CreateActionTypeRequest("act1", "CreateUser", null, TargetType.OBJECT_TYPE, "user", List.of(), null, null, List.of())));

        when(propertyRepository.existsById("p1")).thenReturn(false);
        when(interfaceRepository.existsById("if1")).thenReturn(false);
        when(objectTypeRepository.existsById("user")).thenReturn(false);
        when(linkTypeRepository.existsById("lt1")).thenReturn(false);
        when(actionTypeRepository.existsById("act1")).thenReturn(false);

        service.importOntology(ONT, data, "merge");

        verify(propertyService).createProperty(ONT, data.getProperties().get(0));
        verify(interfaceService).createInterface(ONT, data.getInterfaces().get(0));
        verify(objectTypeService).createObjectType(ONT, data.getObjectTypes().get(0));
        verify(linkTypeService).createLinkType(ONT, data.getLinkTypes().get(0));
        verify(actionTypeService).createActionType(ONT, data.getActionTypes().get(0));
    }

    @Test
    void importOntology_merge_skipsExisting() {
        var data = new OntologyExport();
        data.setProperties(List.of(
                new CreatePropertyRequest("p1", "Name", DataType.STRING, null)));

        when(propertyRepository.existsById("p1")).thenReturn(true);

        service.importOntology(ONT, data, "merge");

        verify(propertyService, never()).createProperty(anyString(), any());
    }

    @Test
    void importOntology_replace_clearsThenCreates() {
        var data = new OntologyExport();
        data.setProperties(List.of(
                new CreatePropertyRequest("p1", "Name", DataType.STRING, null)));

        service.importOntology(ONT, data, "replace");

        verify(actionTypeRepository).deleteAll(anyList());
        verify(linkTypeRepository).deleteAll(anyList());
        verify(objectTypeRepository).deleteAll(anyList());
        verify(interfaceRepository).deleteAll(anyList());
        verify(propertyRepository).deleteAll(anyList());
        verify(propertyService).createProperty(ONT, data.getProperties().get(0));
    }

    @Test
    void importOntology_invalidStrategy() {
        var data = new OntologyExport();
        assertThrows(IllegalArgumentException.class, () -> service.importOntology(ONT, data, "invalid"));
    }

    @Test
    void importOntology_nullData() {
        assertThrows(IllegalArgumentException.class, () -> service.importOntology(ONT, null, "merge"));
    }

    // ---- helpers ----

    private ObjectType ot(String id) {
        var o = new ObjectType();
        o.setId(id);
        o.setDisplayName("OT-" + id);
        return o;
    }

    private LinkType lt(String id, String src, String tgt) {
        var l = new LinkType();
        l.setId(id);
        l.setName("LT-" + id);
        l.setSourceObjectTypeId(src);
        l.setTargetObjectTypeId(tgt);
        return l;
    }

    private ActionType at(String id, TargetType targetType, String targetId) {
        var a = new ActionType();
        a.setId(id);
        a.setName("AT-" + id);
        a.setTargetType(targetType);
        a.setTargetId(targetId);
        return a;
    }
}
