package com.app.controllers;

import com.app.dto.EventDTO;
import com.app.dto.ReviewDTO;
import com.app.dto.ScheduleRequest;
import com.app.dto.ScheduleResponse;
import com.app.services.EventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpSession;

@Controller
public class EventController {

    @Autowired
    private EventService eventService;

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    // ============================================================
    // VIEW ROUTES
    // ============================================================

    @GetMapping("/EventInfoPage")
    public String openEventInfoPage(HttpSession session) {
        if (!isAuthenticated(session))
            return "redirect:/LoginPage";
        return "EventInfoPage";
    }

    @GetMapping("/RegisterToEventPage")
    public String openRegisterToEventPage(HttpSession session) {
        if (!isAuthenticated(session))
            return "redirect:/LoginPage";
        return "RegisterToEventPage";
    }

    @GetMapping("/RegisteredEventsPage")
    public String openRegisteredEventsPage(HttpSession session) {
        if (!isAuthenticated(session))
            return "redirect:/LoginPage";
        return "RegisteredEventsPage";
    }

    // Organizer - openScheduleGenerationPage() - EventCreatePage
    @GetMapping("/EventCreatePage")
    public String openEventCreatePage(HttpSession session) {
        if (!isAuthenticated(session))
            return "redirect:/LoginPage";
        return "EventCreatePage";
    }

    // EventCreatePage - openScheduleGeneration() -> EventController -> open() ->
    // GenerateEventSchedulePage
    @GetMapping("/GenerateEventSchedulePage")
    public String openGenerateEventSchedulePage(HttpSession session) {
        if (!isAuthenticated(session))
            return "redirect:/LoginPage";
        return "GenerateEventSchedulePage";
    }

    // ============================================================
    // API ROUTES
    // ============================================================

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti renginius (Browse Events)
    // GET /api/events
    // Returns all events with organizer info for MainPage
    // Filters out events the participant is already registered for
    // ----------------------------------------------------------------
    @GetMapping("/api/events")
    @ResponseBody
    public ResponseEntity<List<EventDTO>> getAllEvents(HttpSession session) {
        List<EventDTO> events = eventService.getAllEvents();

        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId != null && "participant".equalsIgnoreCase(userRole)) {
            events = eventService.filterOutRegisteredEvents(events, userId);
        }

        return ResponseEntity.ok(events);
    }

    @GetMapping("/api/events/{id}")
    @ResponseBody
    public ResponseEntity<?> getEventById(@PathVariable Long id) {
        try {
            EventDTO event = eventService.getEventById(id);
            return ResponseEntity.ok(event);
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/api/events/recommendations")
    @ResponseBody
    public ResponseEntity<List<EventDTO>> getRecommendedEvents(HttpSession session) {
        List<EventDTO> events = eventService.getRecommendedEvents();

        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId != null && "participant".equalsIgnoreCase(userRole)) {
            events = eventService.filterOutRegisteredEvents(events, userId);
        }

        return ResponseEntity.ok(events);
    }

    @GetMapping("/api/events/{id}/organizer/reviews")
    @ResponseBody
    public ResponseEntity<?> getOrganizerReviews(@PathVariable Long id) {
        try {
            EventDTO event = eventService.getEventById(id);
            if (event.getOrganizerId() == null) {
                return ResponseEntity.ok(List.of());
            }
            List<ReviewDTO> reviews = eventService.getOrganizerReviews(event.getOrganizerId());
            return ResponseEntity.ok(reviews);
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/api/events/registered")
    @ResponseBody
    public ResponseEntity<?> getRegisteredEvents(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        if (userRole == null || !userRole.equalsIgnoreCase("participant")) {
            return ResponseEntity.status(403).body(Map.of("error", "Only participants have registered events"));
        }

        try {
            List<EventDTO> events = eventService.getRegisteredEvents(userId);
            return ResponseEntity.ok(events);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ----------------------------------------------------------------
    // SCHEDULE GENERATION
    // ----------------------------------------------------------------
    // Organizer - submitTimeInfo() - GenerateEventSchedulePage
    @PostMapping("/api/events/generate-schedule")
    @ResponseBody
    public ResponseEntity<ScheduleResponse> generateSchedule(@RequestBody ScheduleRequest request) {
        // EventController - reply show best found schedule - GenerateEventsSchedulePage
        return ResponseEntity.ok(eventService.generateSchedule(request));
    }

    // Organizer - submitChanges() -> GenerateEventsSchedulePage -> updateSchedule()
    // -> EventController
    @PostMapping("/api/events/update-schedule-view")
    @ResponseBody
    public ResponseEntity<ScheduleResponse> updateScheduleView(@RequestBody ScheduleRequest request) {
        if (request.getDuration() == null && request.getStartDate() != null && request.getEndDate() != null) {
            request.setDuration((int) ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1);
        }
        // EventController - reply show updated schedule - GenerateEventsSchedulePage
        return ResponseEntity.ok(eventService.generateSchedule(request));
    }

    // Helper to store selected schedule in session for EventCreatePage
    @PostMapping("/api/events/store-session-schedule")
    @ResponseBody
    public ResponseEntity<?> storeSessionSchedule(@RequestBody ScheduleRequest request, HttpSession session) {
        session.setAttribute("tempEventStartDate", request.getStartDate());
        session.setAttribute("tempEventEndDate", request.getEndDate());
        return ResponseEntity.ok().build();
    }

}
