package com.app.controllers;

import com.app.models.Category;
import com.app.models.Task;
import com.app.models.TaskCompletion;
import com.app.repositories.OverseerRepository;
import com.app.repositories.TaskCompletionRepository;
import com.app.repositories.TaskRepository;
import com.app.services.GoogleAPIBoundary;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
public class TaskController {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private OverseerRepository overseerRepository;

    @Autowired
    private OverseerRepository supervisorRepository;

    @Autowired
    private TaskCompletionRepository taskCompletionRepository;

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    @Transactional
    public boolean updateGroupTaskStatus(Long groupId, Long taskId, boolean completed) {
        try {
            // Must have a completion record initialized via an prior arrival step
            TaskCompletion completion = taskCompletionRepository.findByGroupAndTask(groupId, taskId)
                    .orElseThrow(() -> new RuntimeException("Group must mark arrival first"));

            // Steps 14-15: saveGroupTaskStatus() -> task status saved
            completion.setCompleted(completed);

            // Steps 16-17: saveDepartureTime() -> time saved
            completion.setDepartureDate(LocalDate.now());

            taskCompletionRepository.save(completion);

            // Step 18: returns 'saved' back to OverseerController
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @GetMapping("/api/overseers/groups/{groupId}/tasks/{taskId}/status")
    public ResponseEntity<?> getTaskCompletionStatus(@PathVariable Long groupId,
                                                     @PathVariable Long taskId,
                                                     HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // Looks up if an arrival or completion entry exists in the DB yet
        TaskCompletion status = taskCompletionRepository.findByGroupAndTask(groupId, taskId).orElse(null);

        if (status == null) {
            // Return an empty template state if no record exists yet (meaning group hasn't arrived)
            return ResponseEntity.ok(Map.of(
                    "arrived", false,
                    "completed", false,
                    "departed", false
            ));
        }

        // Return the accurate database persistence indicators
        return ResponseEntity.ok(Map.of(
                "arrived",       status.getArrivalDate() != null,
                "completed",     status.isCompleted(),
                "departed",      status.getDepartureDate() != null,
                "arrivalDate",   status.getArrivalDate() != null ? status.getArrivalDate().toString() : "",
                "departureDate", status.getDepartureDate() != null ? status.getDepartureDate().toString() : ""
        ));
    }

    // Matches Steps 10-13: getEventTasks() -> getTasksByEvent() -> tasks
    @GetMapping("/api/overseers/{supervisorId}/events/{eventId}/tasks")
    public ResponseEntity<?> getTasksByEvent(@PathVariable Long supervisorId,
                                             @PathVariable Long eventId,
                                             HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        // Direct entity level query matching "Task.getAll" pattern from repository
        List<Task> tasks = overseerRepository.findTasksBySupervisorAndEvent(supervisorId, eventId);
        return ResponseEntity.ok(tasks);
    }

    @Autowired
    private GoogleAPIBoundary googleAPIBoundary;

    // VIEW TASKS PAGE (for creator/organizer)
    @GetMapping("/tasks")
    public String openTaskList(HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");

        // FIX: Change "userType" to "userRole" to match UserController
        String userRole = (String) session.getAttribute("userRole");

        List<Task> tasks;

        // Use userRole here
        if ("supervisor".equalsIgnoreCase(userRole)) {
            tasks = taskRepository.getBySupervisor(userId);
        } else {
            tasks = taskRepository.getAll(userId);
        }

        model.addAttribute("tasks", tasks);
        model.addAttribute("userType", userRole); // Keep model attribute name as 'userType' for HTML compatibility
        model.addAttribute("userName", session.getAttribute("userName"));
        model.addAttribute("tasksWithEvent", taskRepository.findTaskIdsAssignedToEvents());

        return "TaskListPage";
    }

    @GetMapping("/tasks/create")
    public String openTaskCreate(HttpSession session, Model model) {

        model.addAttribute("task", new Task());
        model.addAttribute("categories", Category.values());

        return "TaskCreatePage";
    }

    // CREATE TASK
    @PostMapping("/tasks/create")
    public String createTask(@ModelAttribute Task task, HttpSession session,
                             RedirectAttributes redirectAttributes) {

        Long userId = (Long) session.getAttribute("userId");

        String error = validateTask(task);

        if (error != null) {
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/tasks";
        }

        task.setCreatorId(userId);
        taskRepository.createTask(task);

        redirectAttributes.addFlashAttribute("success", "Succesfully created new task");

        return "redirect:/tasks";
    }

    String validateTask(Task task) {

        if(task.getDifficulty() < 1 || task.getDifficulty() > 10)
            return "Task difficulty must be between 1 and 10";

        if(task.getPoints() < 1 || task.getPoints() > 100)
            return "Task points must be between 1 and 100";

        return null;
    }

    @GetMapping("/tasks/edit/{id}")
    public String openTaskEdit(@PathVariable Long id, Model model, HttpSession session) {

        Task task = taskRepository.get(id);

        model.addAttribute("task", task);
        model.addAttribute("categories", Category.values());

        return "TaskEditPage";
    }

    @PostMapping("/tasks/update")
    public String updateTask(@ModelAttribute Task task, HttpSession session,
                             RedirectAttributes redirectAttributes) {

        Long userId = (Long) session.getAttribute("userId");

        String error = validateTask(task);

        if (error != null) {
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/tasks";
        }

        task.setCreatorId(userId);
        taskRepository.update(task);

        redirectAttributes.addFlashAttribute("success", "Succesfully update task");
        return "redirect:/tasks/edit/" + task.getId();
    }

    @GetMapping("/tasks/{id}/assign")
    public String openOverseerList(
            @PathVariable Long id,
            Model model,
            HttpSession session, RedirectAttributes redirectAttributes) {

        Task task = taskRepository.get(id);

        model.addAttribute("task", task);
        model.addAttribute("supervisors", supervisorRepository.findAll());

        redirectAttributes.addFlashAttribute("success", "Succesfully changed supervisor");

        return "SupervisorListPage";
    }

    @PostMapping("/tasks/{id}/assign")
    public String assignOverseer(
            @PathVariable Long id,
            @RequestParam Long supervisorId) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found"));

        task.assignOverseer(supervisorRepository.get(supervisorId));
        taskRepository.update(task);

        return "redirect:/tasks";
    }

    @PostMapping("/tasks/delete/{id}")
    public String deleteTask(@PathVariable Long id) {

        taskRepository.deleteById(id);

        return "redirect:/tasks";
    }

    @GetMapping("/api/tasks/search")
    @ResponseBody
    public List<Map<String, Object>> searchTaskPlaces(
            @RequestParam String q) {

        return googleAPIBoundary.searchPlaces(q);
    }

    @GetMapping("/api/tasks/details")
    @ResponseBody
    public Map<String, Object> getTaskPlaceDetails(
            @RequestParam String placeId) {

        return googleAPIBoundary.getPlaceDetails(placeId);
    }
}