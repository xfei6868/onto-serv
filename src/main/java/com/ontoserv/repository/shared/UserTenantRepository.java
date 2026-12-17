package com.ontoserv.repository.shared;

import com.ontoserv.entity.shared.UserTenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserTenantRepository extends JpaRepository<UserTenant, Long> {
    List<UserTenant> findByUserId(Long userId);
    List<UserTenant> findByTenantId(Long tenantId);
    Optional<UserTenant> findByUserIdAndTenantId(Long userId, Long tenantId);
    boolean existsByUserIdAndTenantId(Long userId, Long tenantId);
}
