//package com.com.app.controllers;
//
//import com.com.app.database.DatabaseConnection;
//import com.com.app.util.HttpUtil;
//import com.com.app.util.SessionManager;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class AdminController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        if (!SessionManager.hasRole(exchange, "admin")) {
//            HttpUtil.sendError(exchange, 403, "Admin access required");
//            return;
//        }
//
//        try {
//            if (path.equals("/api/admin/users") && "GET".equals(method)) {
//                getAllUsersWithRoles(exchange);
//            } else if (path.equals("/api/admin/stats") && "GET".equals(method)) {
//                getStats(exchange);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllUsersWithRoles(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> users = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery("SELECT id, username, email, role, created_at FROM User")) {
//            while (rs.next()) {
//                Map<String, Object> u = new LinkedHashMap<>();
//                u.put("id", rs.getInt("id"));
//                u.put("username", rs.getString("username"));
//                u.put("email", rs.getString("email"));
//                u.put("role", rs.getString("role"));
//                u.put("createdAt", rs.getString("created_at"));
//                users.add(u);
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, users);
//    }
//
//    private void getStats(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        Map<String, Object> stats = new LinkedHashMap<>();
//        try (Statement stmt = conn.createStatement()) {
//            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM User");
//            if (rs.next()) stats.put("totalUsers", rs.getInt("cnt"));
//
//            rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM Event");
//            if (rs.next()) stats.put("totalEvents", rs.getInt("cnt"));
//
//            rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM `Group`");
//            if (rs.next()) stats.put("totalGroups", rs.getInt("cnt"));
//
//            rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM Task");
//            if (rs.next()) stats.put("totalTasks", rs.getInt("cnt"));
//        }
//        HttpUtil.sendJson(exchange, 200, stats);
//    }
//}
