package com.app.util;

import com.sun.net.httpserver.HttpExchange;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SessionManager {

    // Simple in-memory session store: token -> userId
    private static final Map<String, Integer> sessions = new HashMap<>();
    private static final Map<String, String> sessionRoles = new HashMap<>();

    public static String createSession(int userId, String role) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, userId);
        sessionRoles.put(token, role);
        return token;
    }

    public static Integer getUserId(String token) {
        return sessions.get(token);
    }

    public static String getRole(String token) {
        return sessionRoles.get(token);
    }

    public static void invalidate(String token) {
        sessions.remove(token);
        sessionRoles.remove(token);
    }

    public static String extractToken(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        return null;
    }

    public static boolean isAuthenticated(HttpExchange exchange) {
        String token = extractToken(exchange);
        return token != null && sessions.containsKey(token);
    }

    public static boolean hasRole(HttpExchange exchange, String requiredRole) {
        String token = extractToken(exchange);
        if (token == null) return false;
        String role = sessionRoles.get(token);
        return requiredRole.equals(role);
    }
}
