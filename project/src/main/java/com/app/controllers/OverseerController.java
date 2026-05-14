package com.app.controllers;

import com.app.dto.EventDTO;
import com.app.dto.GroupDTO;
import com.app.models.Task;
import com.app.models.TaskCompletion;
import com.app.services.OverseerService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
public class OverseerController {

    @Autowired
    private OverseerService overseerService;

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    private boolean isSupervisor(HttpSession session) {
        return "supervisor".equalsIgnoreCase((String) session.getAttribute("userRole"));
    }

    // ============================================================
    // VIEW ROUTES
    // ============================================================

    // Step 1 in sequence diagram: showSupervisedEvents() → MainPage opens EventsListPage
    @GetMapping("/SupervisedEventsPage")
    public String openSupervisedEventsPage(HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isSupervisor(session))   return "redirect:/MainPage";
        return "SupervisedEventsPage";
    }

    // EventPage view — opened when overseer selects an event (step 9: showEventInfo)
    @GetMapping("/SupervisedEventPage")
    public String openSupervisedEventPage(HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isSupervisor(session))   return "redirect:/MainPage";
        return "SupervisedEventPage";
    }

    // ============================================================
    // API ROUTES
    // ============================================================

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti prižiūrimus renginius  (View supervised events)
    //
    // Sequence steps 1–7:
    //   Overseer → MainPage.showSupervisedEvents()
    //           → EventsListPage.open()
    //           → OverseerController.getEvents()
    //           → EventController.getAll()  (via service)
    //           → Event.getAll()
    //           ← returns event list
    //
    // A supervisor sees only events that contain at least one task
    // assigned to them (tasks.supervisor_id = supervisorId).
    // ----------------------------------------------------------------
    @GetMapping("/api/overseers/{supervisorId}/events")
    @ResponseBody
    public ResponseEntity<?> getSupervisedEvents(@PathVariable Long supervisorId,
                                                 HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        List<EventDTO> events = overseerService.getSupervisedEvents(supervisorId);
        return ResponseEntity.ok(events);
    }

    // ----------------------------------------------------------------
    // Sequence steps 11–14: EventPage.getEventTasks()
    //   → TaskController.getTasksByEvent()
    //   → Task.getAll()
    //   ← task list
    //
    // Returns only tasks for this event that are assigned to this supervisor.
    // ----------------------------------------------------------------
    @GetMapping("/api/overseers/{supervisorId}/events/{eventId}/tasks")
    @ResponseBody
    public ResponseEntity<?> getEventTasks(@PathVariable Long supervisorId,
                                           @PathVariable Long eventId,
                                           HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        List<Task> tasks = overseerService.getTasksForSupervisorInEvent(supervisorId, eventId);
        return ResponseEntity.ok(tasks);
    }

    // ----------------------------------------------------------------
    // Sequence steps 15–18: EventPage.getEventGroups()
    //   → GroupController.getGroupsByEvent()
    //   → Group.getAll()
    //   ← group list
    // ----------------------------------------------------------------
    @GetMapping("/api/overseers/{supervisorId}/events/{eventId}/groups")
    @ResponseBody
    public ResponseEntity<?> getEventGroups(@PathVariable Long supervisorId,
                                            @PathVariable Long eventId,
                                            HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        List<GroupDTO> groups = overseerService.getGroupsForEvent(supervisorId, eventId);
        return ResponseEntity.ok(groups);
    }

    // ----------------------------------------------------------------
    // Sequence steps 19–24: showSelectedGroupInfo()
    //   → EventPage.open()
    //   → GroupController.getGroup()
    //   → Group.getGroup()
    //   ← group info
    // ----------------------------------------------------------------
    @GetMapping("/api/overseers/{supervisorId}/events/{eventId}/groups/{groupId}")
    @ResponseBody
    public ResponseEntity<?> getGroupInfo(@PathVariable Long supervisorId,
                                          @PathVariable Long eventId,
                                          @PathVariable Long groupId,
                                          HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        try {
            GroupDTO group = overseerService.getGroupInfo(supervisorId, eventId, groupId);
            return ResponseEntity.ok(group);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    // Corresponding to Sequence Step 2: markGroupArrival()
    @PostMapping("/api/overseers/groups/{groupId}/tasks/{taskId}/arrival")
    @ResponseBody
    public ResponseEntity<?> markArrival(@PathVariable Long groupId,
                                         @PathVariable Long taskId,
                                         HttpSession session) {
        if (!isAuthenticated(session) || !isSupervisor(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // This triggers the "saveArrivalTime" step in your diagram
        overseerService.markGroupArrival(groupId, taskId);
        return ResponseEntity.ok(Map.of("success", true, "message", "Arrival time saved."));
    }

    // Corresponding to Sequence Step 12: changeTaskStatus()
    @PostMapping("/api/overseers/groups/{groupId}/tasks/{taskId}/status")
    @ResponseBody
    public ResponseEntity<?> updateStatus(@PathVariable Long groupId,
                                          @PathVariable Long taskId,
                                          @RequestParam boolean completed,
                                          HttpSession session) {
        if (!isAuthenticated(session) || !isSupervisor(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // This triggers the "updateGroupTaskStatus" and "saveDepartureTime" steps
        overseerService.updateTaskStatus(groupId, taskId, completed);
        return ResponseEntity.ok(Map.of("success", true, "message", "Task status updated."));
    }

    @GetMapping("/api/overseers/groups/{groupId}/tasks/{taskId}/status")
    @ResponseBody
    public ResponseEntity<?> getTaskCompletionStatus(@PathVariable Long groupId,
                                                     @PathVariable Long taskId,
                                                     HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // Calls the service to find the completion record
        TaskCompletion status = overseerService.getCompletionStatus(groupId, taskId);
        if (status == null) return ResponseEntity.noContent().build();

        return ResponseEntity.ok(Map.of(
                "completed",     status.isCompleted(),
                "arrived",       status.getArrivalDate() != null,
                "departed",      status.getDepartureDate() != null,   // ← add this
                "arrivalDate",   status.getArrivalDate()  != null ? status.getArrivalDate().toString()   : "",
                "departureDate", status.getDepartureDate() != null ? status.getDepartureDate().toString() : ""
        ));
    }

}