package com.ontoserv.dto;

import java.util.List;

public record InterfaceImplementationsResponse(
        String interfaceId,
        String interfaceName,
        List<InterfaceImplementationEntry> implementedBy
) {}
