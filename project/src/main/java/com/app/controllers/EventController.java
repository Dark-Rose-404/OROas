package com.app.controllers;

import com.app.dto.EventDTO;
import com.app.dto.ReviewDTO;
import com.app.services.EventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpSession;

@Controller
public class EventController {

    @Autowired private EventService eventService;

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    // ============================================================
    // VIEW ROUTES
    // ============================================================

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti renginį (View Event)
    // GET /EventInfoPage?eventId={id}
    //
    // Sequence: User → MainPage: viewEvent()
    //           → EventController: showEvent()
    //           → EventService: getEventById()
    //           → EventInfoPage: open()
    // ----------------------------------------------------------------
    @GetMapping("/EventInfoPage")
    public String showEvent(@RequestParam Long eventId, Model model, HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        try {
            EventDTO event = eventService.getEventById(eventId);
            model.addAttribute("event", event);
        } catch (RuntimeException e) {
            model.addAttribute("event", null);
            model.addAttribute("eventError", e.getMessage());
        }

        return "EventInfoPage";
    }

    // ----------------------------------------------------------------
    // USE CASE: Registruotis į renginį (Register to Event) — open page
    // GET /RegisterToEventPage?eventId={id}
    //
    // Sequence: :Participant → :MainPage: showRegistrationPage()
    //           → :EventController: showRegistration()
    //           → :Event: getEventData()
    //           → :EventController: eventData
    //           → :RegisterToEventPage: open()
    // ----------------------------------------------------------------
    @GetMapping("/RegisterToEventPage")
    public String showRegistration(@RequestParam Long eventId, Model model, HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        // :EventController → :Event: getEventData()
        // :Event → :EventController: eventData
        try {
            EventDTO event = eventService.getEventById(eventId);
            model.addAttribute("event", event);
        } catch (RuntimeException e) {
            model.addAttribute("event", null);
            model.addAttribute("eventError", e.getMessage());
        }

        // :EventController → :RegisterToEventPage: open()
        return "RegisterToEventPage";
    }

    // ----------------------------------------------------------------
    // USE CASE: Atšaukti registraciją (Cancel Registration) — close page
    // GET /RegisterToEventPage/close
    //
    // Sequence: :Participant → :RegisterToEventPage: cancelRegistration()
    //           → :EventController: closeRegistration()
    //           → :MainPage: open()
    // ----------------------------------------------------------------
    @GetMapping("/RegisterToEventPage/close")
    public String closeRegistration(HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        // :EventController → :MainPage: open()
        return "redirect:/MainPage";
    }

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti užregistruotus renginius (View Registered Events)
    // GET /RegisteredEventsPage
    //
    // Sequence: :Participant → :MainPage: show RegisteredEventsPage
    //           → :MainPage → :EventController: showRegisteredEvents()
    //           → :EventController → :Event: getRegisteredEvents
    //           → :Event → :EventController: registeredEvents
    //           → :EventController → :RegisteredEventsPage: registeredEvents
    // ----------------------------------------------------------------
    @GetMapping("/RegisteredEventsPage")
    public String showRegisteredEvents(HttpSession session, Model model) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        List<EventDTO> registeredEvents = List.of();

        if (userId != null && "participant".equalsIgnoreCase(userRole)) {
            // :EventController → :Event: getRegisteredEvents
            // :Event → :EventController: registeredEvents
            try {
                registeredEvents = eventService.getRegisteredEvents(userId);
            } catch (RuntimeException e) {
                model.addAttribute("loadError", e.getMessage());
            }
        }

        // :EventController → :RegisteredEventsPage: registeredEvents
        model.addAttribute("registeredEvents", registeredEvents);
        return "RegisteredEventsPage";
    }

    // ============================================================
    // API ROUTES
    // ============================================================

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti renginius (Browse Events)
    // GET /api/events
    //
    // Sequence: User → MainPage: showEvents()
    //           → EventController: getAllEvents()
    //           → EventService: getAllEvents()
    //           → EventController: events
    //           → MainPage: display events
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

}