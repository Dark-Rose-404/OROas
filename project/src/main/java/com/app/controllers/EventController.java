//package com.app.controllers;
//
//import com.app.database.DatabaseConnection;
//import com.app.models.Event;
//import com.app.util.HttpUtil;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class EventController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/events") && "GET".equals(method)) {
//                getAllEvents(exchange);
//            } else if (path.matches("/api/events/\\d+") && "GET".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                getEventById(exchange, id);
//            } else if (path.equals("/api/events") && "POST".equals(method)) {
//                createEvent(exchange);
//            } else if (path.matches("/api/events/\\d+") && "PUT".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                updateEvent(exchange, id);
//            } else if (path.matches("/api/events/\\d+") && "DELETE".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                deleteEvent(exchange, id);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllEvents(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> events = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery("SELECT * FROM events")) {
//            while (rs.next()) {
//                events.add(mapRow(rs));
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, events);
//    }
//
//    private void getEventById(HttpExchange exchange, int id) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM Event WHERE id = ?")) {
//            ps.setInt(1, id);
//            try (ResultSet rs = ps.executeQuery()) {
//                if (rs.next()) {
//                    HttpUtil.sendJson(exchange, 200, mapRow(rs));
//                } else {
//                    HttpUtil.sendError(exchange, 404, "Event not found");
//                }
//            }
//        }
//    }
//
//    private void createEvent(HttpExchange exchange) throws IOException, SQLException {
//        Event event = HttpUtil.parseBody(exchange, Event.class);
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "INSERT INTO Event (title, description, organizer_id, state, location, max_participants) VALUES (?, ?, ?, ?, ?, ?)",
//                Statement.RETURN_GENERATED_KEYS)) {
//            ps.setString(1, event.getName());
//            ps.setString(2, event.getDescription());
//            ps.setInt(3, event.getOrganizerId());
//            ps.setString(4, event.getStatus() != null ? event.getStatus().toString() : "draft");
//            ps.setString(5, event.getStartAddress());
//            ps.setInt(6, event.getMaxParticipants());
//            ps.executeUpdate();
//            try (ResultSet keys = ps.getGeneratedKeys()) {
//                if (keys.next()) {
//                    HttpUtil.sendJson(exchange, 201, Map.of("id", keys.getInt(1), "message", "Event created"));
//                }
//            }
//        }
//    }
//
//    private void updateEvent(HttpExchange exchange, int id) throws IOException, SQLException {
//        Event event = HttpUtil.parseBody(exchange, Event.class);
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "UPDATE Event SET title=?, description=?, state=?, location=?, max_participants=? WHERE id=?")) {
//            ps.setString(1, event.getName());
//            ps.setString(2, event.getDescription());
//            ps.setString(3, event.getStatus().toString());
//            ps.setString(4, event.getStartAddress());
//            ps.setInt(5, event.getMaxParticipants());
//            ps.setInt(6, id);
//            int rows = ps.executeUpdate();
//            if (rows > 0) HttpUtil.sendJson(exchange, 200, Map.of("message", "Event updated"));
//            else HttpUtil.sendError(exchange, 404, "Event not found");
//        }
//    }
//
//    private void deleteEvent(HttpExchange exchange, int id) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Event WHERE id=?")) {
//            ps.setInt(1, id);
//            int rows = ps.executeUpdate();
//            if (rows > 0) HttpUtil.sendJson(exchange, 200, Map.of("message", "Event deleted"));
//            else HttpUtil.sendError(exchange, 404, "Event not found");
//        }
//    }
//
//    private Map<String, Object> mapRow(ResultSet rs) throws SQLException {
//        Map<String, Object> e = new LinkedHashMap<>();
//        e.put("id", rs.getInt("id"));
//        e.put("title", rs.getString("title"));
//        e.put("description", rs.getString("description"));
//        e.put("organizerId", rs.getInt("organizer_id"));
//        e.put("state", rs.getString("state"));
//        e.put("location", rs.getString("location"));
//        e.put("maxParticipants", rs.getInt("max_participants"));
//        return e;
//    }
//}
