//package com.app.controllers;
//
//import com.app.database.DatabaseConnection;
//import com.app.models.User;
//import com.app.util.HttpUtil;
//import com.app.util.SessionManager;
//import com.google.gson.Gson;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//import org.mindrot.jbcrypt.BCrypt;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class UserController implements HttpHandler {
//
//    private final Gson gson = new Gson();
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/users") && "GET".equals(method)) {
//                getAllUsers(exchange);
//            } else if (path.matches("/api/users/\\d+") && "GET".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                getUserById(exchange, id);
//            } else if (path.equals("/api/users") && "POST".equals(method)) {
//                createUser(exchange);
//            } else if (path.matches("/api/users/\\d+") && "PUT".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                updateUser(exchange, id);
//            } else if (path.matches("/api/users/\\d+") && "DELETE".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                deleteUser(exchange, id);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllUsers(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> users = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery("SELECT id, username, email, role FROM User")) {
//            while (rs.next()) {
//                Map<String, Object> u = new LinkedHashMap<>();
//                u.put("id", rs.getInt("id"));
//                u.put("username", rs.getString("username"));
//                u.put("email", rs.getString("email"));
//                u.put("role", rs.getString("role"));
//                users.add(u);
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, users);
//    }
//
//    private void getUserById(HttpExchange exchange, int id) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "SELECT id, username, email, role FROM User WHERE id = ?")) {
//            ps.setInt(1, id);
//            try (ResultSet rs = ps.executeQuery()) {
//                if (rs.next()) {
//                    Map<String, Object> u = new LinkedHashMap<>();
//                    u.put("id", rs.getInt("id"));
//                    u.put("username", rs.getString("username"));
//                    u.put("email", rs.getString("email"));
//                    u.put("role", rs.getString("role"));
//                    HttpUtil.sendJson(exchange, 200, u);
//                } else {
//                    HttpUtil.sendError(exchange, 404, "User not found");
//                }
//            }
//        }
//    }
//
//    private void createUser(HttpExchange exchange) throws IOException, SQLException {
//        User user = HttpUtil.parseBody(exchange, User.class);
//        if (user.getFirstName() == null || user.getEmail() == null || user.getPassword() == null) {
//            HttpUtil.sendError(exchange, 400, "username, email and password are required");
//            return;
//        }
//        String hashed = BCrypt.hashpw(user.getPassword(), BCrypt.gensalt());
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "INSERT INTO User (username, email, password_hash, role) VALUES (?, ?, ?, ?)",
//                Statement.RETURN_GENERATED_KEYS)) {
//            ps.setString(1, user.getFirstName());
//            ps.setString(2, user.getEmail());
//            ps.setString(3, hashed);
//            ps.setString(4, user.getUserType() != null ? user.getUserType().toString() : "participant");
//            ps.executeUpdate();
//            try (ResultSet keys = ps.getGeneratedKeys()) {
//                if (keys.next()) {
//                    Map<String, Object> result = new HashMap<>();
//                    result.put("id", keys.getInt(1));
//                    result.put("message", "User created");
//                    HttpUtil.sendJson(exchange, 201, result);
//                }
//            }
//        }
//    }
//
//    private void updateUser(HttpExchange exchange, int id) throws IOException, SQLException {
//        User user = HttpUtil.parseBody(exchange, User.class);
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "UPDATE User SET username = ?, email = ? WHERE id = ?")) {
//            ps.setString(1, user.getFirstName());
//            ps.setString(2, user.getEmail());
//            ps.setInt(3, id);
//            int rows = ps.executeUpdate();
//            if (rows > 0) {
//                HttpUtil.sendJson(exchange, 200, Map.of("message", "User updated"));
//            } else {
//                HttpUtil.sendError(exchange, 404, "User not found");
//            }
//        }
//    }
//
//    private void deleteUser(HttpExchange exchange, int id) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM User WHERE id = ?")) {
//            ps.setInt(1, id);
//            int rows = ps.executeUpdate();
//            if (rows > 0) {
//                HttpUtil.sendJson(exchange, 200, Map.of("message", "User deleted"));
//            } else {
//                HttpUtil.sendError(exchange, 404, "User not found");
//            }
//        }
//    }
//}
