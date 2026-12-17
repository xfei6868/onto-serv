package com.ontoserv.dto;

import java.util.List;

public record ObjectTypeActionsResponse(
        String objectTypeId,
        List<ActionTypeResponse> actions
) {}
