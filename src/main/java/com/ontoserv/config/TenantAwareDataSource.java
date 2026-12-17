package com.ontoserv.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component("routingDataSource")
@ConditionalOnProperty(name = "ontoserv.multi-tenancy.enabled", havingValue = "true")
public class TenantAwareDataSource extends AbstractRoutingDataSource {

    private final Map<Object, DataSource> tenantDataSources = new ConcurrentHashMap<>();
    private final SharedDbProperties sharedDbProperties;

    public TenantAwareDataSource(SharedDbProperties sharedDbProperties) {
        this.sharedDbProperties = sharedDbProperties;
    }

    @Override
    protected Object determineCurrentLookupKey() {
        return TenantContext.getDbName();
    }

    @Override
    protected DataSource determineTargetDataSource() {
        Object lookupKey = determineCurrentLookupKey();
        if (lookupKey == null) {
            return getResolvedDefaultDataSource();
        }
        return tenantDataSources.computeIfAbsent(lookupKey, this::createTenantDataSource);
    }

    private DataSource createTenantDataSource(Object dbName) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(sharedDbProperties.baseUrl() + "/" + dbName);
        config.setUsername(sharedDbProperties.username());
        config.setPassword(sharedDbProperties.password());
        config.setDriverClassName("org.postgresql.Driver");
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(10000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(600000);
        return new HikariDataSource(config);
    }

    public void registerTenantDb(String dbName) {
        tenantDataSources.computeIfAbsent(dbName, this::createTenantDataSource);
    }
}
