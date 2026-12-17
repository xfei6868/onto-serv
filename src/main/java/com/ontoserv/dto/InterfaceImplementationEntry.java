package com.ontoserv.dto;

import java.util.List;

public record InterfaceImplementationEntry(
        String objectTypeId,
        String objectTypeName,
        boolean compliant,
        List<String> missingPropertyIds
) {}
