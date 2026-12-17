package com.ontoserv.repository;

import com.ontoserv.entity.OntologyBranch;
import com.ontoserv.entity.OntologyBranchId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OntologyBranchRepository extends JpaRepository<OntologyBranch, OntologyBranchId> {
    List<OntologyBranch> findByOntologyIdOrderByUpdatedAtDesc(String ontologyId);
    boolean existsByOntologyIdAndId(String ontologyId, String id);
    void deleteByOntologyId(String ontologyId);
}
