package com.ontoserv.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ontoserv.tenant.datasource")
public record SharedDbProperties(
        String baseUrl,
        String username,
        String password
) {}
