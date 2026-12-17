package com.ontoserv.repository.shared;

import com.ontoserv.entity.shared.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, Long> {
    Optional<Tenant> findByDbName(String dbName);
    boolean existsByDbName(String dbName);
}
