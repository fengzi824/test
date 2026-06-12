package com.dispatch.context;

import io.jsonwebtoken.Claims;

public final class UserContext {
    private static final ThreadLocal<Claims> HOLDER = new ThreadLocal<>();

    private UserContext() {}

    public static void set(Claims claims) {
        HOLDER.set(claims);
    }

    public static Claims get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        Claims c = get();
        return c == null ? null : Long.valueOf(c.getSubject());
    }

    public static String getUserType() {
        Claims c = get();
        return c == null ? null : (String) c.get("userType");
    }

    public static String getRole() {
        Claims c = get();
        return c == null ? null : (String) c.get("role");
    }

    public static void clear() {
        HOLDER.remove();
    }
}
