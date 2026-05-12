package com.app.controllers;

import com.app.models.Category;
import com.app.models.Task;
import com.app.repositories.TaskRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

@Controller
public class TaskController {

    @Autowired
    private TaskRepository taskRepository;

    // VIEW TASKS PAGE (for creator/organizer)
    @GetMapping("/tasks")
    public String openTasksPage(HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("userRole");

        if (userId == null) {
            return "redirect:/login";
        }

        List<Task> tasks;

        if ("organizer".equalsIgnoreCase(role)) {
            tasks = taskRepository.getAll(userId);
        } else {
            tasks = List.of();
        }

        model.addAttribute("tasks", tasks);
        model.addAttribute("userName", session.getAttribute("userName"));

        return "TaskListPage";
    }

    @GetMapping("/tasks/create")
    public String openTaskCreate(HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/login";
        }

        model.addAttribute("task", new Task());
        model.addAttribute("categories", Category.values());

        return "TaskCreatePage";
    }

    // CREATE TASK
    @PostMapping("/tasks/create")
    public String createTask(@ModelAttribute Task task,
                             HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/login";
        }

        task.setCreatorId(userId);

        taskRepository.save(task);

        return "redirect:/tasks";
    }
}