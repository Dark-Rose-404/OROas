//package com.app.controllers;
//
//import com.app.database.DatabaseConnection;
//import com.app.util.HttpUtil;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//
//import java.io.IOException;
//import java.sql.*;
//import java.util.*;
//
//public class OverseerController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/overseers") && "GET".equals(method)) {
//                getAllOverseers(exchange);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllOverseers(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> list = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery(
//                     "SELECT o.id, u.username, u.email FROM Overseer o JOIN User u ON o.user_id=u.id")) {
//            while (rs.next()) {
//                Map<String, Object> o = new LinkedHashMap<>();
//                o.put("id", rs.getInt("id"));
//                o.put("username", rs.getString("username"));
//                o.put("email", rs.getString("email"));
//                list.add(o);
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, list);
//    }
//}
