package com.ontoserv.repository;

import com.ontoserv.entity.Ontology;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OntologyRepository extends JpaRepository<Ontology, String> {
    List<Ontology> findAllByOrderByNameAsc();
}
