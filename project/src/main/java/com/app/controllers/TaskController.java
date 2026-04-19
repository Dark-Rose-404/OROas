//package com.app.controllers;
//
//import com.app.database.DatabaseConnection;
//import com.app.models.Task;
//import com.app.util.HttpUtil;
//import com.sun.net.httpserver.HttpExchange;
//import com.sun.net.httpserver.HttpHandler;
//
//import java.io.IOException;
//import java.sql.*;
//import java.sql.Date;
//import java.util.*;
//
//public class TaskController implements HttpHandler {
//
//    @Override
//    public void handle(HttpExchange exchange) throws IOException {
//        String method = exchange.getRequestMethod();
//        String path = exchange.getRequestURI().getPath();
//
//        if ("OPTIONS".equals(method)) { HttpUtil.handleOptions(exchange); return; }
//
//        try {
//            if (path.equals("/api/tasks") && "GET".equals(method)) {
//                getAllTasks(exchange);
//            } else if (path.matches("/api/tasks/\\d+") && "GET".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                getTaskById(exchange, id);
//            } else if (path.equals("/api/tasks") && "POST".equals(method)) {
//                createTask(exchange);
//            } else if (path.matches("/api/tasks/\\d+") && "PUT".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                updateTask(exchange, id);
//            } else if (path.matches("/api/tasks/\\d+") && "DELETE".equals(method)) {
//                int id = Integer.parseInt(path.split("/")[3]);
//                deleteTask(exchange, id);
//            } else {
//                HttpUtil.sendError(exchange, 404, "Endpoint not found");
//            }
//        } catch (SQLException e) {
//            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
//        }
//    }
//
//    private void getAllTasks(HttpExchange exchange) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        List<Map<String, Object>> tasks = new ArrayList<>();
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery(
//                     "SELECT t.*, ts.status FROM Task t LEFT JOIN Task_status ts ON t.id = ts.task_id")) {
//            while (rs.next()) {
//                tasks.add(mapRow(rs));
//            }
//        }
//        HttpUtil.sendJson(exchange, 200, tasks);
//    }
//
//    private void getTaskById(HttpExchange exchange, int id) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "SELECT t.*, ts.status FROM Task t LEFT JOIN Task_status ts ON t.id = ts.task_id WHERE t.id=?")) {
//            ps.setInt(1, id);
//            try (ResultSet rs = ps.executeQuery()) {
//                if (rs.next()) HttpUtil.sendJson(exchange, 200, mapRow(rs));
//                else HttpUtil.sendError(exchange, 404, "Task not found");
//            }
//        }
//    }
//
//    private void createTask(HttpExchange exchange) throws IOException, SQLException {
//        Task task = HttpUtil.parseBody(exchange, Task.class);
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        conn.setAutoCommit(false);
//        try {
//            int taskId;
//            try (PreparedStatement ps = conn.prepareStatement(
//                    "INSERT INTO Task (event_id, title, description, assigned_to, due_date) VALUES (?, ?, ?, ?, ?)",
//                    Statement.RETURN_GENERATED_KEYS)) {
//                ps.setInt(1, task.getEventId());
//                ps.setString(2, task.getTitle());
//                ps.setString(3, task.getDescription());
//                ps.setInt(4, task.getAssignedTo());
//                ps.setDate(5, task.getDueDate() != null ? Date.valueOf(task.getDueDate()) : null);
//                ps.executeUpdate();
//                try (ResultSet keys = ps.getGeneratedKeys()) {
//                    keys.next();
//                    taskId = keys.getInt(1);
//                }
//            }
//            try (PreparedStatement ps2 = conn.prepareStatement(
//                    "INSERT INTO Task_status (task_id, status) VALUES (?, 'todo')")) {
//                ps2.setInt(1, taskId);
//                ps2.executeUpdate();
//            }
//            conn.commit();
//            HttpUtil.sendJson(exchange, 201, Map.of("id", taskId, "message", "Task created"));
//        } catch (SQLException e) {
//            conn.rollback();
//            throw e;
//        } finally {
//            conn.setAutoCommit(true);
//        }
//    }
//
//    private void updateTask(HttpExchange exchange, int id) throws IOException, SQLException {
//        Task task = HttpUtil.parseBody(exchange, Task.class);
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement(
//                "UPDATE Task SET title=?, description=?, assigned_to=?, due_date=? WHERE id=?")) {
//            ps.setString(1, task.getTitle());
//            ps.setString(2, task.getDescription());
//            ps.setInt(3, task.getAssignedTo());
//            ps.setDate(4, task.getDueDate() != null ? Date.valueOf(task.getDueDate()) : null);
//            ps.setInt(5, id);
//            int rows = ps.executeUpdate();
//            if (rows > 0) {
//                if (task.getStatus() != null) {
//                    try (PreparedStatement ps2 = conn.prepareStatement(
//                            "UPDATE Task_status SET status=? WHERE task_id=?")) {
//                        ps2.setString(1, task.getStatus());
//                        ps2.setInt(2, id);
//                        ps2.executeUpdate();
//                    }
//                }
//                HttpUtil.sendJson(exchange, 200, Map.of("message", "Task updated"));
//            } else {
//                HttpUtil.sendError(exchange, 404, "Task not found");
//            }
//        }
//    }
//
//    private void deleteTask(HttpExchange exchange, int id) throws IOException, SQLException {
//        Connection conn = DatabaseConnection.getInstance().getConnection();
//        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Task WHERE id=?")) {
//            ps.setInt(1, id);
//            int rows = ps.executeUpdate();
//            if (rows > 0) HttpUtil.sendJson(exchange, 200, Map.of("message", "Task deleted"));
//            else HttpUtil.sendError(exchange, 404, "Task not found");
//        }
//    }
//
//    private Map<String, Object> mapRow(ResultSet rs) throws SQLException {
//        Map<String, Object> t = new LinkedHashMap<>();
//        t.put("id", rs.getInt("id"));
//        t.put("eventId", rs.getInt("event_id"));
//        t.put("title", rs.getString("title"));
//        t.put("description", rs.getString("description"));
//        t.put("assignedTo", rs.getInt("assigned_to"));
//        t.put("dueDate", rs.getString("due_date"));
//        t.put("status", rs.getString("status"));
//        return t;
//    }
//}
