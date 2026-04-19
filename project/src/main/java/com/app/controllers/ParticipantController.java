//package com.app.controllers;
//
//import com.app.database.DatabaseConnection;
//import com.app.models.Registration;
//import com.app.util.HttpUtil;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class ParticipantController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/participants") && "GET".equals(method)) {
//                getAllParticipants(exchange);
//            } else if (path.matches("/api/participants/\\d+/registrations") && "GET".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                getParticipantRegistrations(exchange, id);
//            } else if (path.equals("/api/participants/register") && "POST".equals(method)) {
//                registerToEvent(exchange);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllParticipants(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> list = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery(
//                     "SELECT p.id, u.username, u.email FROM Participant p JOIN User u ON p.user_id=u.id")) {
//            while (rs.next()) {
//                Map<String, Object> p = new LinkedHashMap<>();
//                p.put("id", rs.getInt("id"));
//                p.put("username", rs.getString("username"));
//                p.put("email", rs.getString("email"));
//                list.add(p);
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, list);
//    }
//
//    private void getParticipantRegistrations(HttpExchange exchange, int participantId) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> list = new ArrayList<>();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "SELECT r.id, r.event_id, e.title, r.status, r.registered_at " +
//                "FROM Registracion r JOIN Event e ON r.event_id=e.id WHERE r.participant_id=?")) {
//            ps.setInt(1, participantId);
//            try (ResultSet rs = ps.executeQuery()) {
//                while (rs.next()) {
//                    Map<String, Object> reg = new LinkedHashMap<>();
//                    reg.put("id", rs.getInt("id"));
//                    reg.put("eventId", rs.getInt("event_id"));
//                    reg.put("eventTitle", rs.getString("title"));
//                    reg.put("status", rs.getString("status"));
//                    reg.put("registeredAt", rs.getString("registered_at"));
//                    list.add(reg);
//                }
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, list);
//    }
//
//    private void registerToEvent(HttpExchange exchange) throws IOException, SQLException {
//        Registration reg = HttpUtil.parseBody(exchange, Registration.class);
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        // Check if already registered
//        try (PreparedStatement check = conn.prepareStatement(
//                "SELECT id FROM Registracion WHERE event_id=? AND participant_id=?")) {
//            check.setInt(1, Math.toIntExact(reg.getEventId()));
//            check.setInt(2, Math.toIntExact(reg.getParticipantId()));
//            try (ResultSet rs = check.executeQuery()) {
//                if (rs.next()) {
//                    HttpUtil.sendError(exchange, 409, "Already registered to this event");
//                    return;
//                }
//            }
//        }
//        try (PreparedStatement ps = conn.prepareStatement(
//                "INSERT INTO Registracion (event_id, participant_id, status) VALUES (?, ?, 'pending')",
//                Statement.RETURN_GENERATED_KEYS)) {
//            ps.setInt(1, Math.toIntExact(reg.getEventId()));
//            ps.setInt(2, Math.toIntExact(reg.getParticipantId()));
//            ps.executeUpdate();
//            try (ResultSet keys = ps.getGeneratedKeys()) {
//                if (keys.next())
//                    HttpUtil.sendJson(exchange, 201, Map.of("id", keys.getInt(1), "message", "Registered successfully"));
//            }
//        }
//    }
//}
