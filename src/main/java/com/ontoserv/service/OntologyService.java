package com.ontoserv.service;

import com.ontoserv.dto.*;

import java.util.List;

public interface OntologyService {
    OntologyResponse createOntology(CreateOntologyRequest request);
    OntologyResponse getOntology(String ontologyId);
    List<OntologyResponse> listOntologies();
    OntologyResponse updateOntology(String ontologyId, UpdateOntologyRequest request);
    void deleteOntology(String ontologyId);
    GraphResponse getGraph(String ontologyId, String namespace, String tags);
    SearchResponse search(String ontologyId, String keyword, String type);
    PagedResponse<ObjectTypeResponse> getObjects(String ontologyId, String namespace, String tags, int page, int size);
    GraphResponse getSubgraph(String ontologyId, String objectTypeId, int depth);
    OntologyExport exportOntology(String ontologyId);
    void importOntology(String ontologyId, OntologyExport data, String strategy);
}
