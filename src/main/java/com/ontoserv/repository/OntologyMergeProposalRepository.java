package com.ontoserv.repository;

import com.ontoserv.entity.OntologyMergeProposal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OntologyMergeProposalRepository extends JpaRepository<OntologyMergeProposal, Long> {
    List<OntologyMergeProposal> findByOntologyIdOrderByCreatedAtDesc(String ontologyId);
    List<OntologyMergeProposal> findByOntologyIdAndSourceBranchIdOrderByCreatedAtDesc(String ontologyId, String sourceBranchId);
    void deleteByOntologyId(String ontologyId);
}
