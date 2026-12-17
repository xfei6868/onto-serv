package com.ontoserv.repository;

import com.ontoserv.entity.Property;
import com.ontoserv.enums.DataType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PropertyRepository extends JpaRepository<Property, String> {
    Page<Property> findByDataType(DataType dataType, Pageable pageable);

    // Ontology-scoped queries
    List<Property> findByOntologyId(String ontologyId);
    Page<Property> findByOntologyId(String ontologyId, Pageable pageable);
    Page<Property> findByOntologyIdAndDataType(String ontologyId, DataType dataType, Pageable pageable);
}
