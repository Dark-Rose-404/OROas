package com.app.controllers;

import com.app.dto.EventDTO;
import com.app.dto.GroupDTO;
import com.app.models.Task;
import com.app.models.TaskCompletion;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
public class OverseerController {

    @Autowired private EventController eventController;
    @Autowired private TaskController taskController;
    @Autowired private GroupController groupController;

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    private boolean isSupervisor(HttpSession session) {
        return "supervisor".equalsIgnoreCase((String) session.getAttribute("userRole"));
    }

    // ============================================================
    // VIEW ROUTES
    // ============================================================

    @GetMapping("/SupervisedEventsPage")
    public String openSupervisedEventsPage(HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isSupervisor(session))   return "redirect:/MainPage";
        return "SupervisedEventsPage";
    }

    @GetMapping("/SupervisedEventPage")
    public String openSupervisedEventPage(HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isSupervisor(session))   return "redirect:/MainPage";
        return "SupervisedEventPage";
    }

    @GetMapping("/api/overseers/{supervisorId}/events")
    @ResponseBody
    public ResponseEntity<?> getSupervisedEvents(@PathVariable Long supervisorId, HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // Delegates to EventController as shown in the sequence diagram
        List<EventDTO> events = eventController.getEvents(supervisorId);
        return ResponseEntity.ok(events);
    }

    // -------------------------------------------------------------------------
    // Alt Block 1: [wants to mark group's arrival]
    // Steps 1-2: markArrival() -> markGroupArrival()
    // -------------------------------------------------------------------------
    @PostMapping("/api/overseers/groups/{groupId}/tasks/{taskId}/arrival")
    @ResponseBody
    public ResponseEntity<?> markArrival(@PathVariable Long groupId,
                                         @PathVariable Long taskId,
                                         HttpSession session) {
        if (!isAuthenticated(session) || !isSupervisor(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // Step 3: markGroupArrival() calls groupController.saveArrivalTime()
        boolean success = groupController.saveArrivalTime(groupId, taskId);

        if (success) {
            // Steps 9-10: returns success to EventPage -> show success message
            return ResponseEntity.ok(Map.of("success", true, "message", "Arrival time and status saved."));
        } else {
            return ResponseEntity.status(500).body(Map.of("error", "Failed to save arrival data."));
        }
    }

    // -------------------------------------------------------------------------
    // Alt Block 2: [wants to change group's task status]
    // Steps 11-12: changeTaskStatus() -> changeTaskStatus()
    // -------------------------------------------------------------------------
    @PostMapping("/api/overseers/groups/{groupId}/tasks/{taskId}/status")
    @ResponseBody
    public ResponseEntity<?> updateStatus(@PathVariable Long groupId,
                                          @PathVariable Long taskId,
                                          @RequestParam boolean completed,
                                          HttpSession session) {
        if (!isAuthenticated(session) || !isSupervisor(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // Step 13: changeTaskStatus() calls taskController.updateGroupTaskStatus()
        boolean success = taskController.updateGroupTaskStatus(groupId, taskId, completed);

        if (success) {
            // Steps 19-20: returns success to EventPage -> show success message
            return ResponseEntity.ok(Map.of("success", true, "message", "Task status and departure saved."));
        } else {
            return ResponseEntity.status(400).body(Map.of("error", "Failed to update status. Ensure arrival was marked first."));
        }
    }


}