package com.ontoserv.config;

public final class TenantContext {

    private static final ThreadLocal<TenantData> CONTEXT = new ThreadLocal<>();

    private TenantContext() {}

    public record TenantData(Long tenantId, String dbName) {}

    public static void set(TenantData data) {
        CONTEXT.set(data);
    }

    public static TenantData get() {
        return CONTEXT.get();
    }

    public static Long getTenantId() {
        TenantData ctx = CONTEXT.get();
        return ctx != null ? ctx.tenantId() : null;
    }

    public static String getDbName() {
        TenantData ctx = CONTEXT.get();
        return ctx != null ? ctx.dbName() : null;
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
