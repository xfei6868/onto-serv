package com.ontoserv.repository;

import com.ontoserv.entity.OntologySnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OntologySnapshotRepository extends JpaRepository<OntologySnapshot, Long> {
    List<OntologySnapshot> findAllByOrderByCreatedAtDesc();
    List<OntologySnapshot> findByOntologyIdOrderByCreatedAtDesc(String ontologyId);
}
