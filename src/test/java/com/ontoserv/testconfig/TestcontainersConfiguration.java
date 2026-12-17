package com.ontoserv.testconfig;

import org.springframework.boot.test.context.TestConfiguration;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {
    // Testcontainers auto-starts via jdbc:tc:postgresql:16-alpine:/// URL in application-test.yml.
    // No explicit @Bean needed. This class exists as a marker for @Import.
}
