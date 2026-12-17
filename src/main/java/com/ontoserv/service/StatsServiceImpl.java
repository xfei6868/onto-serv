package com.ontoserv.service;

import com.ontoserv.dto.StatsResponse;
import com.ontoserv.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StatsServiceImpl implements StatsService {

    private final PropertyRepository propertyRepository;
    private final InterfaceRepository interfaceRepository;
    private final ObjectTypeRepository objectTypeRepository;
    private final LinkTypeRepository linkTypeRepository;
    private final ActionTypeRepository actionTypeRepository;

    public StatsServiceImpl(PropertyRepository propertyRepository, InterfaceRepository interfaceRepository,
                             ObjectTypeRepository objectTypeRepository, LinkTypeRepository linkTypeRepository,
                             ActionTypeRepository actionTypeRepository) {
        this.propertyRepository = propertyRepository;
        this.interfaceRepository = interfaceRepository;
        this.objectTypeRepository = objectTypeRepository;
        this.linkTypeRepository = linkTypeRepository;
        this.actionTypeRepository = actionTypeRepository;
    }

    @Override
    public StatsResponse getStats(String ontologyId) {
        return new StatsResponse(
                propertyRepository.findByOntologyId(ontologyId).size(),
                interfaceRepository.findByOntologyId(ontologyId).size(),
                objectTypeRepository.findByOntologyId(ontologyId).size(),
                linkTypeRepository.findByOntologyId(ontologyId).size(),
                actionTypeRepository.findByOntologyId(ontologyId).size()
        );
    }
}
