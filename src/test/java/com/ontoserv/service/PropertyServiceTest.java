package com.ontoserv.service;

import com.ontoserv.dto.*;
import com.ontoserv.entity.Property;
import com.ontoserv.enums.DataType;
import com.ontoserv.exception.DuplicatePropertyException;
import com.ontoserv.exception.PropertyNotFoundException;
import com.ontoserv.exception.PropertyReferencedException;
import com.ontoserv.mapper.PropertyMapper;
import com.ontoserv.repository.OntologyRepository;
import com.ontoserv.repository.PropertyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PropertyServiceTest {

    private static final String ONT = "test-ontology";

    @Mock
    private PropertyRepository repository;

    @Mock
    private PropertyMapper mapper;

    @Mock
    private OntologyRepository ontologyRepository;

    @InjectMocks
    private PropertyServiceImpl service;

    // ---- helpers ----

    private static PropertyResponse mockResponse(String id) {
        return new PropertyResponse(id, "Name", DataType.STRING, Map.of(), 0, null, null);
    }

    private static Property mockEntity(String id) {
        var entity = new Property(id, "Name", DataType.STRING, Map.of());
        entity.setOntologyId(ONT);
        return entity;
    }

    // ---- create tests ----

    @Test
    void createProperty_success() {
        var request = new CreatePropertyRequest("email", "Email", DataType.STRING, Map.of("regex", ".+@.+"));
        var entity = mockEntity("email");
        var response = mockResponse("email");

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("email")).thenReturn(false);
        when(mapper.toEntity(request, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response);

        var result = service.createProperty(ONT, request);
        assertEquals("email", result.id());
        verify(repository).save(entity);
    }

    @Test
    void createProperty_duplicateId_throwsConflict() {
        var request = new CreatePropertyRequest("email", "Email", DataType.STRING, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("email")).thenReturn(true);
        assertThrows(DuplicatePropertyException.class, () -> service.createProperty(ONT, request));
    }

    @Test
    void createProperty_enumType_missingValues_throwsIllegalArgument() {
        var request = new CreatePropertyRequest("status", "Status", DataType.ENUM, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.createProperty(ONT, request));
    }

    @Test
    void createProperty_enumType_emptyValues_throwsIllegalArgument() {
        var request = new CreatePropertyRequest("status", "Status", DataType.ENUM, Map.of("values", List.of()));
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("status")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.createProperty(ONT, request));
    }

    @Test
    void createProperty_arrayType_missingItemType_throwsIllegalArgument() {
        var request = new CreatePropertyRequest("tags", "Tags", DataType.ARRAY, null);
        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.createProperty(ONT, request));
    }

    @Test
    void createProperty_nullValidationRules_defaultsToEmptyMap() {
        var request = new CreatePropertyRequest("desc", "Description", DataType.STRING, null);
        var entity = mockEntity("desc");
        var response = mockResponse("desc");

        when(ontologyRepository.existsById(ONT)).thenReturn(true);
        when(repository.existsById("desc")).thenReturn(false);
        when(mapper.toEntity(request, ONT)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response);

        var result = service.createProperty(ONT, request);
        assertNotNull(result.validationRules());
    }

    // ---- get tests ----

    @Test
    void getProperty_found() {
        var entity = mockEntity("email");
        var response = mockResponse("email");

        when(repository.findById("email")).thenReturn(Optional.of(entity));
        when(mapper.toResponse(entity)).thenReturn(response);

        var result = service.getProperty(ONT, "email");
        assertEquals("email", result.id());
    }

    @Test
    void getProperty_notFound_throwsNotFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(PropertyNotFoundException.class, () -> service.getProperty(ONT, "nonexistent"));
    }

    // ---- update tests ----

    @Test
    void updateProperty_success() {
        var entity = mockEntity("email");
        var request = new UpdatePropertyRequest("New Name", Map.of("regex", ".+@.+"));
        var response = new PropertyResponse("email", "New Name", DataType.STRING, Map.of("regex", ".+@.+"), 0, null, null);

        when(repository.findById("email")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response);

        var result = service.updateProperty(ONT, "email", request);
        assertEquals("New Name", result.name());
        verify(mapper).updateEntity(entity, request);
    }

    @Test
    void updateProperty_notFound() {
        var request = new UpdatePropertyRequest("Name", null);
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(PropertyNotFoundException.class, () -> service.updateProperty(ONT, "nonexistent", request));
    }

    @Test
    void updateProperty_badValidationRules_throwsIllegalArgument() {
        var entity = mockEntity("email");
        entity.setDataType(DataType.ENUM);
        var request = new UpdatePropertyRequest("Name", Map.of("bad", "no-values"));

        when(repository.findById("email")).thenReturn(Optional.of(entity));
        assertThrows(IllegalArgumentException.class, () -> service.updateProperty(ONT, "email", request));
    }

    @Test
    void updateProperty_stringBadRegexType_throwsIllegalArgument() {
        var entity = mockEntity("email");
        entity.setDataType(DataType.STRING);
        var request = new UpdatePropertyRequest("Name", Map.of("regex", 123));

        when(repository.findById("email")).thenReturn(Optional.of(entity));
        assertThrows(IllegalArgumentException.class, () -> service.updateProperty(ONT, "email", request));
    }

    // ---- delete tests ----

    @Test
    void deleteProperty_success() {
        var entity = mockEntity("email");
        when(repository.findById("email")).thenReturn(Optional.of(entity));
        service.deleteProperty(ONT, "email");
        verify(repository).delete(entity);
    }

    @Test
    void deleteProperty_notFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(PropertyNotFoundException.class, () -> service.deleteProperty(ONT, "nonexistent"));
    }

    @Test
    void deleteProperty_referenced_throwsConflict() {
        var entity = mockEntity("email");
        entity.setRefCount(3);
        when(repository.findById("email")).thenReturn(Optional.of(entity));
        assertThrows(PropertyReferencedException.class, () -> service.deleteProperty(ONT, "email"));
        verify(repository, never()).delete(any());
    }

    // ---- list tests ----

    @Test
    void listProperties_noFilter() {
        var page = new PageImpl<>(List.of(mockEntity("a"), mockEntity("b")), PageRequest.of(0, 20), 2);
        when(repository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(mockResponse("x"));

        var result = service.listProperties(ONT, null, 0, 20);
        assertEquals(2, result.totalElements());
        assertEquals(2, result.content().size());
    }

    @Test
    void listProperties_filterByDataType() {
        var page = new PageImpl<>(List.of(mockEntity("email")), PageRequest.of(0, 20, Sort.by("id")), 1);
        when(repository.findByOntologyIdAndDataType(eq(ONT), eq(DataType.STRING), any(Pageable.class))).thenReturn(page);
        when(mapper.toResponse(any())).thenReturn(mockResponse("email"));

        var result = service.listProperties(ONT, DataType.STRING, 0, 20);
        assertEquals(1, result.totalElements());
    }

    @Test
    void listProperties_empty() {
        var page = new PageImpl<Property>(List.of(), PageRequest.of(0, 20), 0);
        when(repository.findByOntologyId(eq(ONT), any(Pageable.class))).thenReturn(page);

        var result = service.listProperties(ONT, null, 0, 20);
        assertEquals(0, result.totalElements());
        assertTrue(result.content().isEmpty());
    }

    // ---- ref count tests ----

    @Test
    void incrementRefCount_success() {
        var entity = mockEntity("email");
        entity.setRefCount(1);
        when(repository.findById("email")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        service.incrementRefCount(ONT, "email");
        assertEquals(2, entity.getRefCount());
    }

    @Test
    void decrementRefCount_success() {
        var entity = mockEntity("email");
        entity.setRefCount(3);
        when(repository.findById("email")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        service.decrementRefCount(ONT, "email");
        assertEquals(2, entity.getRefCount());
    }

    @Test
    void decrementRefCount_doesNotGoBelowZero() {
        var entity = mockEntity("email");
        entity.setRefCount(0);
        when(repository.findById("email")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        service.decrementRefCount(ONT, "email");
        assertEquals(0, entity.getRefCount());
    }
}
