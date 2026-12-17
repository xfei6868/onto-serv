package com.ontoserv.dto;

import java.util.List;

public record InterfaceStatusResponse(
        String interfaceId,
        String interfaceName,
        boolean compliant,
        List<String> missingPropertyIds
) {}
