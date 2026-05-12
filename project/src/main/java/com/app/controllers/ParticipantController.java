package com.app.controllers;

import com.app.models.FreeDay;
import com.app.models.Participant;
import com.app.models.User;
import com.app.repositories.FreeDayRepository;
import com.app.repositories.ParticipantRepository;
import com.app.repositories.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
public class ParticipantController {

    @Autowired
    private ParticipantRepository participantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FreeDayRepository freeDayRepository;

    // ============================================================
    // VIEW FREE DAYS
    // ============================================================

    @GetMapping("/FreeDaysPage")
    public String openFreeDaysPage(HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null || !"participant".equalsIgnoreCase(userRole)) {
            return "redirect:/LoginPage";
        }

        // 3. getUserDays() - Day(entity)
        List<FreeDay> freeDays = freeDayRepository.findByParticipantId(userId);

        model.addAttribute("freeDays", freeDays);
        model.addAttribute("userName", session.getAttribute("userName"));

        // 5. open() - FreeDaysPage
        return "FreeDaysPage";
    }

    // ============================================================
    // ADD FREE DAYS
    // ============================================================

    // 4. addFreeDays() - ParticipantController
    @PostMapping("/FreeDaysPage/add")
    public String addFreeDays(@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpSession session, RedirectAttributes redirectAttributes) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null || !"participant".equalsIgnoreCase(userRole)) {
            return "redirect:/LoginPage";
        }

        Participant participant = participantRepository.findById(userId).orElse(null);
        if (participant != null) {
            FreeDay freeDay = new FreeDay();
            freeDay.setDate(date);
            freeDay.setParticipant(participant);
            // 5. addFreeDays() - Day(entity)
            freeDayRepository.save(freeDay);
            // 7. show success message
            redirectAttributes.addFlashAttribute("successMessage", "Free day added successfully!");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Participant profile not found.");
        }

        return "redirect:/FreeDaysPage";
    }

    // ============================================================
    // REMOVE FREE DAYS
    // ============================================================

    // Remove free days: 6. deleteFreeDays() - ParticipantController
    @PostMapping("/FreeDaysPage/remove/{id}")
    public String deleteFreeDays(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null || !"participant".equalsIgnoreCase(userRole)) {
            return "redirect:/LoginPage";
        }

        FreeDay freeDay = freeDayRepository.findById(id).orElse(null);
        if (freeDay != null && freeDay.getParticipant().getId().equals(userId)) {
            // 7. deleteFreeDays() - Day(entity)
            freeDayRepository.delete(freeDay);
            // 9. show success message
            redirectAttributes.addFlashAttribute("successMessage", "Free day removed successfully!");
        }

        return "redirect:/FreeDaysPage";
    }
}
