package com.ontoserv.repository;

import com.ontoserv.entity.ObjectType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ObjectTypeRepository extends JpaRepository<ObjectType, String> {
    Page<ObjectType> findByNamespace(String namespace, Pageable pageable);

    @Query(value = "SELECT * FROM object_type WHERE tags @> :tag_array::jsonb",
           countQuery = "SELECT count(*) FROM object_type WHERE tags @> :tag_array::jsonb",
           nativeQuery = true)
    Page<ObjectType> findByTagsContaining(@Param("tag_array") String tagArray, Pageable pageable);

    @Query(value = "SELECT * FROM object_type WHERE property_bindings @> :binding::jsonb",
           nativeQuery = true)
    List<ObjectType> findByPropertyBindingsContaining(@Param("binding") String binding);

    @Query(value = "SELECT * FROM object_type WHERE implemented_interface_ids @> :id_array::jsonb",
           nativeQuery = true)
    List<ObjectType> findByImplementedInterfaceId(@Param("id_array") String idArray);

    // Ontology-scoped queries
    List<ObjectType> findByOntologyId(String ontologyId);
    Page<ObjectType> findByOntologyId(String ontologyId, Pageable pageable);
    boolean existsByOntologyIdAndDisplayName(String ontologyId, String displayName);
    List<ObjectType> findByOntologyIdAndDisplayName(String ontologyId, String displayName);
    Page<ObjectType> findByOntologyIdAndNamespace(String ontologyId, String namespace, Pageable pageable);

    @Query(value = "SELECT * FROM object_type WHERE ontology_id = :ontologyId AND tags @> :tag_array::jsonb",
           countQuery = "SELECT count(*) FROM object_type WHERE ontology_id = :ontologyId AND tags @> :tag_array::jsonb",
           nativeQuery = true)
    Page<ObjectType> findByOntologyIdAndTagsContaining(
            @Param("ontologyId") String ontologyId,
            @Param("tag_array") String tagArray, Pageable pageable);

    @Query(value = "SELECT * FROM object_type WHERE ontology_id = :ontologyId AND property_bindings @> :binding::jsonb",
           nativeQuery = true)
    List<ObjectType> findByOntologyIdAndPropertyBindingsContaining(
            @Param("ontologyId") String ontologyId,
            @Param("binding") String binding);

    @Query(value = "SELECT * FROM object_type WHERE ontology_id = :ontologyId AND implemented_interface_ids @> :id_array::jsonb",
           nativeQuery = true)
    List<ObjectType> findByOntologyIdAndImplementedInterfaceId(
            @Param("ontologyId") String ontologyId,
            @Param("id_array") String idArray);
}
