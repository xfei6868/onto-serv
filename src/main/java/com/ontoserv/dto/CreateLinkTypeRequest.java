package com.ontoserv.dto;

import com.ontoserv.enums.Cardinality;
import com.ontoserv.enums.Semantic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateLinkTypeRequest(
        @NotBlank @Pattern(regexp = "^[a-z][a-z0-9._]{0,254}$") String id,
        @NotBlank @Size(max = 255) String name,
        @NotBlank String sourceObjectTypeId,
        @NotBlank String targetObjectTypeId,
        Cardinality cardinality,
        String reverseName,
        Boolean bidirectional,
        Semantic semantic,
        List<PropertyBinding> propertyBindings
) {}
