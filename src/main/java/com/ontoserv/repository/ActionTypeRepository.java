package com.ontoserv.repository;

import com.ontoserv.entity.ActionType;
import com.ontoserv.enums.TargetType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActionTypeRepository extends JpaRepository<ActionType, String> {
    Page<ActionType> findByTargetType(TargetType targetType, Pageable pageable);
    Page<ActionType> findByTargetId(String targetId, Pageable pageable);
    Page<ActionType> findByTargetTypeAndTargetId(TargetType targetType, String targetId, Pageable pageable);

    @Query(value = "SELECT * FROM action_type WHERE parameters @> :param::jsonb",
           nativeQuery = true)
    List<ActionType> findByParametersContaining(@Param("param") String param);

    // Ontology-scoped queries
    List<ActionType> findByOntologyId(String ontologyId);
    Page<ActionType> findByOntologyId(String ontologyId, Pageable pageable);
    Page<ActionType> findByOntologyIdAndTargetType(String ontologyId, TargetType targetType, Pageable pageable);
    Page<ActionType> findByOntologyIdAndTargetId(String ontologyId, String targetId, Pageable pageable);
    Page<ActionType> findByOntologyIdAndTargetTypeAndTargetId(String ontologyId, TargetType targetType, String targetId, Pageable pageable);

    @Query(value = "SELECT * FROM action_type WHERE ontology_id = :ontologyId AND parameters @> :param::jsonb",
           nativeQuery = true)
    List<ActionType> findByOntologyIdAndParametersContaining(
            @Param("ontologyId") String ontologyId,
            @Param("param") String param);
}
