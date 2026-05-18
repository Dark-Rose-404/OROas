//package com.com.app.controllers;
//
//import com.com.app.database.DatabaseConnection;
//import com.com.app.util.HttpUtil;
//import com.com.app.util.SessionManager;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//import org.mindrot.jbcrypt.BCrypt;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class AuthController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/auth/login") && "POST".equals(method)) {
//                login(exchange);
//            } else if (path.equals("/api/auth/logout") && "POST".equals(method)) {
//                logout(exchange);
//            } else if (path.equals("/api/auth/register") && "POST".equals(method)) {
//                register(exchange);
//            } else if (path.equals("/api/auth/me") && "GET".equals(method)) {
//                me(exchange);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void login(HttpExchange exchange) throws IOException, SQLException {
//        Map<?, ?> body = HttpUtil.parseBody(exchange, Map.class);
//        String email = (String) body.get("email");
//        String password = (String) body.get("password");
//
//        if (email == null || password == null) {
//            HttpUtil.sendError(exchange, 400, "Email and password are required");
//            return;
//        }
//
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "SELECT id, username, email, password_hash, role FROM User WHERE email=?")) {
//            ps.setString(1, email);
//            try (ResultSet rs = ps.executeQuery()) {
//                if (rs.next()) {
//                    String hash = rs.getString("password_hash");
//                    if (BCrypt.checkpw(password, hash)) {
//                        int userId = rs.getInt("id");
//                        String role = rs.getString("role");
//                        String token = SessionManager.createSession(userId, role);
//                        Map<String, Object> result = new LinkedHashMap<>();
//                        result.put("token", token);
//                        result.put("userId", userId);
//                        result.put("username", rs.getString("username"));
//                        result.put("role", role);
//                        HttpUtil.sendJson(exchange, 200, result);
//                    } else {
//                        HttpUtil.sendError(exchange, 401, "Invalid credentials");
//                    }
//                } else {
//                    HttpUtil.sendError(exchange, 401, "Invalid credentials");
//                }
//            }
//        }
//    }
//
//    private void logout(HttpExchange exchange) throws IOException {
//        String token = SessionManager.extractToken(exchange);
//        if (token != null) SessionManager.invalidate(token);
//        HttpUtil.sendJson(exchange, 200, Map.of("message", "Logged out"));
//    }
//
//    private void register(HttpExchange exchange) throws IOException, SQLException {
//        Map<?, ?> body = HttpUtil.parseBody(exchange, Map.class);
//        String username = (String) body.get("username");
//        String email    = (String) body.get("email");
//        String password = (String) body.get("password");
//        String role     = body.get("role") != null ? (String) body.get("role") : "participant";
//
//        if (username == null || email == null || password == null) {
//            HttpUtil.sendError(exchange, 400, "username, email and password are required");
//            return;
//        }
//
//        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        conn.setAutoCommit(false);
//        try {
//            int userId;
//            try (PreparedStatement ps = conn.prepareStatement(
//                    "INSERT INTO User (username, email, password_hash, role) VALUES (?, ?, ?, ?)",
//                    Statement.RETURN_GENERATED_KEYS)) {
//                ps.setString(1, username);
//                ps.setString(2, email);
//                ps.setString(3, hash);
//                ps.setString(4, role);
//                ps.executeUpdate();
//                try (ResultSet keys = ps.getGeneratedKeys()) {
//                    keys.next();
//                    userId = keys.getInt(1);
//                }
//            }
//            // Insert into role-specific table
//            String roleTable = switch (role) {
//                case "admin"       -> "Administratorius";
//                case "organizer"   -> "Organizer";
//                case "overseer"    -> "Overseer";
//                default            -> "Participant";
//            };
//            try (PreparedStatement ps2 = conn.prepareStatement(
//                    "INSERT INTO " + roleTable + " (user_id) VALUES (?)")) {
//                ps2.setInt(1, userId);
//                ps2.executeUpdate();
//            }
//            conn.commit();
//            HttpUtil.sendJson(exchange, 201, Map.of("id", userId, "message", "Registered successfully"));
//        } catch (SQLException e) {
//            conn.rollback();
//            if (e.getMessage().contains("Duplicate")) {
//                HttpUtil.sendError(exchange, 409, "Email or username already exists");
//            } else {
//                throw e;
//            }
//        } finally {
//            conn.setAutoCommit(true);
//        }
//    }
//
//    private void me(HttpExchange exchange) throws IOException, SQLException {
//        if (!SessionManager.isAuthenticated(exchange)) {
//            HttpUtil.sendError(exchange, 401, "Not authenticated");
//            return;
//        }
//        String token = SessionManager.extractToken(exchange);
//        int userId = SessionManager.getUserId(token);
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "SELECT id, username, email, role FROM User WHERE id=?")) {
//            ps.setInt(1, userId);
//            try (ResultSet rs = ps.executeQuery()) {
//                if (rs.next()) {
//                    Map<String, Object> u = new LinkedHashMap<>();
//                    u.put("id", rs.getInt("id"));
//                    u.put("username", rs.getString("username"));
//                    u.put("email", rs.getString("email"));
//                    u.put("role", rs.getString("role"));
//                    HttpUtil.sendJson(exchange, 200, u);
//                }
//            }
//        }
//    }
//}
