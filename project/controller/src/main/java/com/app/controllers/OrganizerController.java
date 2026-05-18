//package com.com.app.controllers;
//
//import com.com.app.database.DatabaseConnection;
//import com.com.app.util.HttpUtil;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class OrganizerController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/organizers") && "GET".equals(method)) {
//                getAllOrganizers(exchange);
//            } else if (path.matches("/api/organizers/\\d+/events") && "GET".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                getOrganizerEvents(exchange, id);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllOrganizers(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> list = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery(
//                     "SELECT o.id, u.username, u.email, o.organization_name FROM Organizer o JOIN User u ON o.user_id=u.id")) {
//            while (rs.next()) {
//                Map<String, Object> o = new LinkedHashMap<>();
//                o.put("id", rs.getInt("id"));
//                o.put("username", rs.getString("username"));
//                o.put("email", rs.getString("email"));
//                o.put("organizationName", rs.getString("organization_name"));
//                list.add(o);
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, list);
//    }
//
//    private void getOrganizerEvents(HttpExchange exchange, int organizerId) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> events = new ArrayList<>();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "SELECT * FROM Event WHERE organizer_id=?")) {
//            ps.setInt(1, organizerId);
//            try (ResultSet rs = ps.executeQuery()) {
//                while (rs.next()) {
//                    Map<String, Object> e = new LinkedHashMap<>();
//                    e.put("id", rs.getInt("id"));
//                    e.put("title", rs.getString("title"));
//                    e.put("state", rs.getString("state"));
//                    e.put("location", rs.getString("location"));
//                    events.add(e);
//                }
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, events);
//    }
//}
