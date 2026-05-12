package com.app.controllers;

import com.app.dto.EventDTO;
import com.app.dto.ReviewDTO;
import com.app.services.EventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/events")
public class EventController {

    @Autowired private EventService eventService;

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti renginius  (Browse Events)
    // GET /api/events
    // Returns all events with organizer info for MainPage
    // Filters out events the participant is already registered for
    // ----------------------------------------------------------------
    @GetMapping
    public ResponseEntity<List<EventDTO>> getAllEvents(HttpSession session) {
        List<EventDTO> events = eventService.getAllEvents();
        
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");
        
        if (userId != null && "participant".equalsIgnoreCase(userRole)) {
            events = eventService.filterOutRegisteredEvents(events, userId);
        }
        
        return ResponseEntity.ok(events);
    }

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti renginį  (View Single Event)
    // GET /api/events/{id}
    // Returns event details with organizer info for EventInfoPage
    // ----------------------------------------------------------------
    @GetMapping("/{id}")
    public ResponseEntity<?> getEventById(@PathVariable Long id) {
        try {
            EventDTO event = eventService.getEventById(id);
            return ResponseEntity.ok(event);
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    // ----------------------------------------------------------------
    // USE CASE: Renginių rekomendacijos  (Event Recommendations)
    // GET /api/events/recommendations
    // Returns top recommended events for the user
    // Filters out events the participant is already registered for
    // ----------------------------------------------------------------
    @GetMapping("/recommendations")
    public ResponseEntity<List<EventDTO>> getRecommendedEvents(HttpSession session) {
        List<EventDTO> events = eventService.getRecommendedEvents();
        
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");
        
        if (userId != null && "participant".equalsIgnoreCase(userRole)) {
            events = eventService.filterOutRegisteredEvents(events, userId);
        }
        
        return ResponseEntity.ok(events);
    }

    // ----------------------------------------------------------------
    // USE CASE: Peržiūrėti atsiliepimus apie organizatorių
    // (View Organizer Reviews)
    // GET /api/events/{id}/organizer/reviews
    // Returns reviews about the event's organizer
    // ----------------------------------------------------------------
    @GetMapping("/{id}/organizer/reviews")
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

    // ----------------------------------------------------------------
    // GET REGISTERED EVENTS
    // GET /api/events/registered
    // ----------------------------------------------------------------
    @GetMapping("/registered")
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
}
