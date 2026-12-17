package com.ontoserv.repository;

import com.ontoserv.entity.InterfaceDef;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Repository
public interface InterfaceRepository extends JpaRepository<InterfaceDef, String> {
    List<InterfaceDef> findByOntologyId(String ontologyId);
    Page<InterfaceDef> findByOntologyId(String ontologyId, Pageable pageable);
}
