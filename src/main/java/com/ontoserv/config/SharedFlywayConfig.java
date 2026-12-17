package com.ontoserv.config;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
@ConditionalOnProperty(name = "ontoserv.multi-tenancy.enabled", havingValue = "true")
public class SharedFlywayConfig {

    @Bean
    public Flyway sharedFlyway(@Qualifier("sharedDataSource") DataSource sharedDataSource) {
        return Flyway.configure()
                .dataSource(sharedDataSource)
                .locations("classpath:db/migration_shared")
                .table("flyway_schema_history_shared")
                .load();
    }

    @Bean
    public FlywayMigrationStrategy sharedFlywayMigrationStrategy(
            @Qualifier("sharedFlyway") Flyway sharedFlyway) {
        return flyway -> {
            // Run the primary (tenant) Flyway first
            flyway.migrate();
            // Then run the shared Flyway
            sharedFlyway.migrate();
        };
    }
}
