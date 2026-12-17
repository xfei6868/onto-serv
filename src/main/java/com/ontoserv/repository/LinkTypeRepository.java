package com.ontoserv.repository;

import com.ontoserv.entity.LinkType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LinkTypeRepository extends JpaRepository<LinkType, String> {
    Page<LinkType> findBySourceObjectTypeId(String sourceObjectTypeId, Pageable pageable);
    Page<LinkType> findByTargetObjectTypeId(String targetObjectTypeId, Pageable pageable);

    boolean existsBySourceObjectTypeIdAndTargetObjectTypeIdAndReverseName(
            String sourceObjectTypeId, String targetObjectTypeId, String reverseName);

    @Query(value = "SELECT * FROM link_type WHERE property_bindings @> :binding::jsonb",
           nativeQuery = true)
    List<LinkType> findByPropertyBindingsContaining(@Param("binding") String binding);

    // Ontology-scoped queries
    List<LinkType> findByOntologyId(String ontologyId);
    Page<LinkType> findByOntologyId(String ontologyId, Pageable pageable);
    Page<LinkType> findByOntologyIdAndSourceObjectTypeId(String ontologyId, String sourceObjectTypeId, Pageable pageable);
    Page<LinkType> findByOntologyIdAndTargetObjectTypeId(String ontologyId, String targetObjectTypeId, Pageable pageable);

    @Query(value = "SELECT * FROM link_type WHERE ontology_id = :ontologyId AND property_bindings @> :binding::jsonb",
           nativeQuery = true)
    List<LinkType> findByOntologyIdAndPropertyBindingsContaining(
            @Param("ontologyId") String ontologyId,
            @Param("binding") String binding);
}
