package com.app.controllers;

import com.app.models.Category;
import com.app.models.Task;
import com.app.repositories.SupervisorRepository;
import com.app.repositories.TaskRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@Controller
public class TaskController {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private SupervisorRepository supervisorRepository;

    // VIEW TASKS PAGE (for creator/organizer)
    @GetMapping("/tasks")
    public String openTaskList(HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("userId");

        List<Task> tasks = taskRepository.getAll(userId);
        Set<Long> tasksWithEvent = taskRepository.findTaskIdsAssignedToEvents();

        model.addAttribute("tasks", tasks);
        model.addAttribute("userName", session.getAttribute("userName"));
        model.addAttribute("tasksWithEvent", tasksWithEvent);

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
    public String createTask(@ModelAttribute Task task, HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if(!validateTask(task))
        {
            return "redirect:/tasks";
        }

        task.setCreatorId(userId);

        taskRepository.createTask(task);

        return "redirect:/tasks";
    }

    Boolean validateTask(Task task) {
        return true;
    }

    @GetMapping("/tasks/edit/{id}")
    public String openTaskEdit(@PathVariable Long id, Model model, HttpSession session) {

        Task task = taskRepository.get(id);

        model.addAttribute("task", task);
        model.addAttribute("categories", Category.values());

        return "TaskEditPage";
    }

    @PostMapping("/tasks/update")
    public String updateTask(@ModelAttribute Task task, HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if(!validateTask(task))
        {
            return "redirect:/tasks";
        }

        task.setCreatorId(userId);
        taskRepository.update(task);

        return "redirect:/tasks/edit/" + task.getId();
    }

    @GetMapping("/tasks/{id}/assign")
    public String openOverseerList(
            @PathVariable Long id,
            Model model,
            HttpSession session) {

        if (session.getAttribute("userId") == null) {
            return "redirect:/login";
        }

        Task task = taskRepository.get(id);

        model.addAttribute("task", task);
        model.addAttribute("supervisors", supervisorRepository.findAll());

        return "SupervisorListPage";
    }

    @PostMapping("/tasks/{id}/assign")
    public String assignOverseer(
            @PathVariable Long id,
            @RequestParam Long supervisorId) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Task not found"));

        task.assignOverseer(supervisorRepository.get(supervisorId));
        taskRepository.update(task);

        return "redirect:/tasks";
    }

    @PostMapping("/tasks/delete/{id}")
    public String deleteTask(@PathVariable Long id) {

        taskRepository.deleteById(id);

        return "redirect:/tasks";
    }
}