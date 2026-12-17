package com.ontoserv.config;

import com.ontoserv.entity.shared.Tenant;
import com.ontoserv.repository.shared.TenantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@ConditionalOnProperty(name = "ontoserv.multi-tenancy.enabled", havingValue = "true")
public class TenantFilter extends OncePerRequestFilter {

    private final TenantRepository tenantRepository;

    public TenantFilter(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String tenantIdHeader = request.getHeader("X-Tenant-Id");

        if (tenantIdHeader == null || tenantIdHeader.isBlank()) {
            // No tenant header — proceed without tenant context (backward compat)
            filterChain.doFilter(request, response);
            return;
        }

        Long tenantId;
        try {
            tenantId = Long.parseLong(tenantIdHeader.trim());
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid X-Tenant-Id header");
            return;
        }

        Tenant tenant = tenantRepository.findById(tenantId).orElse(null);
        if (tenant == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Tenant not found: " + tenantId);
            return;
        }

        if (!"ACTIVE".equals(tenant.getStatus())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Tenant is not active: " + tenant.getStatus());
            return;
        }

        TenantContext.set(new TenantContext.TenantData(tenant.getId(), tenant.getDbName()));
        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // Endpoints that manage tenants themselves don't need a tenant header
        return path.startsWith("/api/admin/");
    }
}
