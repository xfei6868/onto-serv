package com.ontoserv.repository.shared;

import com.ontoserv.entity.shared.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    List<UserRole> findByUserId(Long userId);
    List<UserRole> findByUserIdAndTenantId(Long userId, Long tenantId);
    List<UserRole> findByRoleId(Long roleId);
}
