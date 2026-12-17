package com.ontoserv.dto;

import com.ontoserv.enums.Cardinality;
import com.ontoserv.enums.Semantic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateLinkTypeRequest(
        @NotBlank @Size(max = 255) String name,
        Cardinality cardinality,
        String reverseName,
        Boolean bidirectional,
        Semantic semantic,
        List<PropertyBinding> propertyBindings
) {}
