//package com.app.controllers;
//
//import com.app.database.DatabaseConnection;
//import com.app.models.Review;
//import com.app.util.HttpUtil;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class ReviewController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/reviews") && "GET".equals(method)) {
//                getAllReviews(exchange);
//            } else if (path.matches("/api/reviews/event/\\d+") && "GET".equals(method)) {
//                int eventId = Integer.parseInt(path.split("/")[4]);
//                getReviewsByEvent(exchange, eventId);
//            } else if (path.equals("/api/reviews") && "POST".equals(method)) {
//                createReview(exchange);
//            } else if (path.matches("/api/reviews/\\d+") && "DELETE".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                deleteReview(exchange, id);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllReviews(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> reviews = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery("SELECT * FROM Review")) {
//            while (rs.next()) reviews.add(mapRow(rs));
//        }
//        HttpUtil.sendJson(exchange, 200, reviews);
//    }
//
//    private void getReviewsByEvent(HttpExchange exchange, int eventId) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> reviews = new ArrayList<>();
//        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM Review WHERE event_id=?")) {
//            ps.setInt(1, eventId);
//            try (ResultSet rs = ps.executeQuery()) {
//                while (rs.next()) reviews.add(mapRow(rs));
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, reviews);
//    }
//
//    private void createReview(HttpExchange exchange) throws IOException, SQLException {
//        Review review = HttpUtil.parseBody(exchange, Review.class);
//        if (review.getRating() < 1 || review.getRating() > 5) {
//            HttpUtil.sendError(exchange, 400, "Rating must be between 1 and 5");
//            return;
//        }
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "INSERT INTO Review (event_id, participant_id, rating) VALUES (?, ?, ?)",
//                Statement.RETURN_GENERATED_KEYS)) {
//            ps.setInt(1, Math.toIntExact(review.getEventId()));
//            ps.setInt(2, Math.toIntExact(review.getParticipantId()));
//            ps.setDouble(3, review.getRating());
//            ps.executeUpdate();
//            try (ResultSet keys = ps.getGeneratedKeys()) {
//                if (keys.next())
//                    HttpUtil.sendJson(exchange, 201, Map.of("id", keys.getInt(1), "message", "Review created"));
//            }
//        }
//    }
//
//    private void deleteReview(HttpExchange exchange, int id) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Review WHERE id=?")) {
//            ps.setInt(1, id);
//            int rows = ps.executeUpdate();
//            if (rows > 0) HttpUtil.sendJson(exchange, 200, Map.of("message", "Review deleted"));
//            else HttpUtil.sendError(exchange, 404, "Review not found");
//        }
//    }
//
//    private Map<String, Object> mapRow(ResultSet rs) throws SQLException {
//        Map<String, Object> r = new LinkedHashMap<>();
//        r.put("id", rs.getInt("id"));
//        r.put("eventId", rs.getInt("event_id"));
//        r.put("participantId", rs.getInt("participant_id"));
//        r.put("rating", rs.getInt("rating"));
////        r.put("comment", rs.getString("comment"));
//        r.put("createdAt", rs.getString("created_at"));
//        return r;
//    }
//}
