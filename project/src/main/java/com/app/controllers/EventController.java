package com.app.controllers;

import com.app.dto.EventDTO;
import com.app.dto.ReviewDTO;
import com.app.dto.ScheduleRequest;
import com.app.dto.ScheduleResponse;
import com.app.models.Event;
import com.app.models.Organizer;
import com.app.models.Registration;
import com.app.models.Task;
import com.app.repositories.EventRepository;
import com.app.repositories.RegistrationRepository;
import com.app.repositories.TaskRepository;
import com.app.services.EventService;
import com.app.services.GoogleAPIBoundary;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Stack;
import java.util.stream.Collectors;

@Controller
public class EventController {

    @Autowired
    private EventService eventService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private GoogleAPIBoundary googleAPIBoundary;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private com.app.repositories.ParticipantRepository Participant;

    // ============================================================
    // HELPERS
    // ============================================================

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    private Event getDraftEvent(HttpSession session) {

        Event event = (Event) session.getAttribute("eventDraft");

        if (event == null) {
            event = new Event();
            session.setAttribute("eventDraft", event);
        }

        return event;
    }

    private void updateDraftEvent(Event draft, Event formEvent) {

        draft.setName(formEvent.getName());
        draft.setDescription(formEvent.getDescription());
        draft.setStartDate(formEvent.getStartDate());
        draft.setEndDate(formEvent.getEndDate());
    }

    // ============================================================
    // VIEW ROUTES
    // ============================================================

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

    @GetMapping("/RegisterToEventPage")
    public String showRegistration(@RequestParam Long eventId, Model model, HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        try {
            EventDTO event = eventService.getEventById(eventId);
            model.addAttribute("event", event);
        } catch (RuntimeException e) {
            model.addAttribute("event", null);
            model.addAttribute("eventError", e.getMessage());
        }

        return "RegisterToEventPage";
    }

    @GetMapping("/RegisterToEventPage/close")
    public String closeRegistration(HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        return "redirect:/MainPage";
    }

    @GetMapping("/RegisteredEventsPage")
    public String showRegisteredEvents(HttpSession session, Model model) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        List<EventDTO> registeredEvents = List.of();

        if (userId != null && "participant".equalsIgnoreCase(userRole)) {
            try {
                registeredEvents = eventService.getRegisteredEvents(userId);
            } catch (RuntimeException e) {
                model.addAttribute("loadError", e.getMessage());
            }
        }

        model.addAttribute("registeredEvents", registeredEvents);
        return "RegisteredEventsPage";
    }

    // ============================================================
    // EVENT CREATION FLOW
    // ============================================================

    @GetMapping("/EventCreatePage")
    public String openEventCreatePage(HttpSession session) {
        if (!isAuthenticated(session))
            return "redirect:/LoginPage";
        return "EventCreatePage";
    }

    @GetMapping("/GenerateEventSchedulePage")
    public String openGenerateEventSchedulePage(HttpSession session) {
        if (!isAuthenticated(session))
            return "redirect:/LoginPage";
        return "GenerateEventSchedulePage";
    }

    @GetMapping("/events/create/new")
    public String openEventCreate(HttpSession session) {

        session.setAttribute("eventDraft", new Event());

        return "redirect:/events/create";
    }

    @GetMapping("/events/create")
    public String openEventCreatePage(HttpSession session,
                                      Model model) {

        if (!isAuthenticated(session)) {
            return "redirect:/LoginPage";
        }

        Event event = getDraftEvent(session);

        model.addAttribute("event", event);

        return "EventCreatePage";
    }


    @PostMapping("/events/route")
    public String openRoutePage(@ModelAttribute Event formEvent,
                                HttpSession session,
                                Model model) {

        Event event = getDraftEvent(session);

        updateDraftEvent(event, formEvent);

        session.setAttribute("eventDraft", event);

        model.addAttribute("event", event);
        model.addAttribute("tasks", taskRepository.getUnused());

        return "RouteGenerationTaskListPage";
    }

    @PostMapping("/events/route/generate")
    public String generateRoute(@RequestParam(required = false) List<Long> taskIds,
                                HttpSession session,
                                Model model) {

        Event event = getDraftEvent(session);

        if (taskIds != null && !taskIds.isEmpty()) {

            List<Task> tasks = taskRepository.findAllById(taskIds);
            List<Task> bestRoute = solveRoute(tasks);

            applyTaskOrder(event, bestRoute);
        }

        session.setAttribute("eventDraft", event);

        model.addAttribute("event", event);
        model.addAttribute("tasks", event.getTasks());

        return "RouteGenerationPage";
    }

    @PostMapping("/events/route/update-order")
    public String updateTaskPositions(@RequestParam List<Long> taskIds,
                                      HttpSession session,
                                      Model model) {

        Event event = getDraftEvent(session);

        List<Task> tasks = taskRepository.findAllById(taskIds);

        Map<Long, Task> map = tasks.stream()
                .collect(Collectors.toMap(Task::getId, t -> t));

        List<Task> ordered = new ArrayList<>();

        for (Long id : taskIds) {

            Task task = map.get(id);
            if (task != null) {
                ordered.add(task);
            }
        }

        applyTaskOrder(event, ordered);

        session.setAttribute("eventDraft", event);

        model.addAttribute("event", event);
        model.addAttribute("tasks", event.getTasks());

        return "RouteGenerationPage";
    }

    private void applyTaskOrder(Event event, List<Task> orderedTasks) {

        List<Task> normalized = new ArrayList<>();

        for (int i = 0; i < orderedTasks.size(); i++) {

            Task task = orderedTasks.get(i);
            task.setSequenceNumber(i + 1);

            normalized.add(task);
        }

        event.setTasks(normalized);
    }

    @GetMapping("/events/route/back")
    public String finishRoute() {
        return "redirect:/events/create";
    }

    @PostMapping("/events/schedule")
    public String openGenerateEventSchedulePage(@ModelAttribute Event formEvent,
                                                HttpSession session,
                                                Model model) {

        Event event = getDraftEvent(session);

        updateDraftEvent(event, formEvent);

        session.setAttribute("eventDraft", event);

        model.addAttribute("event", event);

        return "GenerateEventSchedulePage";
    }

    @GetMapping("/events/schedule/back")
    public String backFromSchedule() {
        return "redirect:/events/create";
    }

    @PostMapping("/api/events/generate-schedule")
    @ResponseBody
    public ResponseEntity<ScheduleResponse> generateSchedule(@RequestBody ScheduleRequest request) {

        return ResponseEntity.ok(
                eventService.generateSchedule(request)
        );
    }

    @PostMapping("/api/events/update-schedule-view")
    @ResponseBody
    public ResponseEntity<ScheduleResponse> updateScheduleView(@RequestBody ScheduleRequest request) {

        if (request.getDuration() == null
                && request.getStartDate() != null
                && request.getEndDate() != null) {

            request.setDuration(
                    (int) ChronoUnit.DAYS.between(
                            request.getStartDate(),
                            request.getEndDate()
                    ) + 1
            );
        }

        return ResponseEntity.ok(
                eventService.generateSchedule(request)
        );
    }

    @PostMapping("/api/events/store-session-schedule")
    @ResponseBody
    public ResponseEntity<?> storeSessionSchedule(@RequestBody ScheduleRequest request, HttpSession session) {
        session.setAttribute("tempEventStartDate", request.getStartDate());
        session.setAttribute("tempEventEndDate", request.getEndDate());
        return ResponseEntity.ok().build();
    }

    // ============================================================
    // FINAL EVENT CREATION
    // ============================================================

    @PostMapping("/events/create/final")
    public String createEvent(HttpSession session) {

        Event event = (Event) session.getAttribute("eventDraft");
        Long userId = (Long) session.getAttribute("userId");

        if (!validateEvent(event)) {
            return "redirect:/events/create";
        }

        Organizer organizer = new Organizer();
        organizer.setId(userId);

        event.setOrganizer(organizer);
        event.setStatus(Event.EventStatus.not_started);
        List<Event> events = new ArrayList<>();
        events.add(event);

        // SAVE POSITIONS ONLY NOW
        List<Task> tasks = event.getTasks();

        event.setStartAddress(tasks.get(0).getAddress());
        event.setEndAddress(tasks.get(tasks.size() - 1).getAddress());
        eventRepository.createEvent(event);

        for (int i = 0; i < tasks.size(); i++) {

            Task task = tasks.get(i);
            task.setSequenceNumber(i + 1);
            task.setEvents(events);
            taskRepository.save(task);
        }

        session.removeAttribute("eventDraft");

        return "redirect:/MainPage";
    }

    boolean validateEvent(Event event){
        if(event.getTasks() == null)
            return false;

        return event.getStartDate() != null;
    }


    @GetMapping("/api/events")
    @ResponseBody
    public ResponseEntity<List<EventDTO>> getAllEvents(HttpSession session) {

        List<EventDTO> events = eventService.getAllEvents();

        Long userId = (Long) session.getAttribute("userId");

        String userRole = (String) session.getAttribute("userRole");

        if (userId != null  && "participant".equalsIgnoreCase(userRole)) {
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

            return ResponseEntity
                    .status(404)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/api/events/recommendations")
    @ResponseBody
    public ResponseEntity<List<EventDTO>> getRecommendedEvents(HttpSession session) {

        List<EventDTO> events = eventService.getRecommendedEvents();

        Long userId = (Long) session.getAttribute("userId");

        String userRole = (String) session.getAttribute("userRole");

        if (userId != null
                && "participant".equalsIgnoreCase(userRole)) {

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

            List<ReviewDTO> reviews =
                    eventService.getOrganizerReviews(
                            event.getOrganizerId()
                    );

            return ResponseEntity.ok(reviews);

        } catch (RuntimeException e) {

            return ResponseEntity
                    .status(404)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/api/events/registered")
    @ResponseBody
    public ResponseEntity<?> getRegisteredEvents(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {

            return ResponseEntity
                    .status(401)
                    .body(Map.of("error", "Unauthorized"));
        }

        if (userRole == null
                || !userRole.equalsIgnoreCase("participant")) {

            return ResponseEntity
                    .status(403)
                    .body(Map.of(
                            "error",
                            "Only participants have registered events"
                    ));
        }

        try {

            List<EventDTO> events =
                    eventService.getRegisteredEvents(userId);

            return ResponseEntity.ok(events);

        } catch (RuntimeException e) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    private List<Task> solveRoute(List<Task> tasks) {

        double[] bestDistance = {Double.MAX_VALUE};
        List<Task> bestRoute = getRouteWithGreedy(tasks, bestDistance);
        getRouteWithBranchAndBounds(tasks, bestRoute, bestDistance);

        return bestRoute;
    }

    private List<Task> getRouteWithGreedy(List<Task> tasks, double[] bestDistance) {

        List<Task> notUsed = new ArrayList<>(tasks);
        List<Task> route = new ArrayList<>();
        Task previous = null;

        double total = 0;

        while(notUsed.size() > 0)
        {
            TaskWeight result = chooseTaskWithLowestWeight(previous, notUsed);
            notUsed.remove(result.task);
            route.add(result.task);
            total += result.weight;
            previous = result.task;
        }

        bestDistance[0] = total;
        return route;
    }

    public record TaskWeight(
            Task task,
            double weight
    ) {}

    TaskWeight chooseTaskWithLowestWeight(Task previous, List<Task> tasks){

        Task task = tasks.get(0);
        double weight = calculateWeight(previous, task);

        int n = tasks.size();

        for(int i=1; i < n; i++)
        {
            double w = calculateWeight(previous, tasks.get(i));

            if(w < weight)
            {
                task = tasks.get(i);
                weight = w;
            }
        }

        return new TaskWeight(task, weight);
    }

    private record RouteState(
            List<Task> route,
            List<Task> remaining,
            double distance
    ) {}

    private void getRouteWithBranchAndBounds(
            List<Task> tasks,
            List<Task> bestRoute,
            double[] bestDistance
    ) {

        Stack<RouteState> stack = new Stack<>();

        for (Task start : tasks) {

            List<Task> route = new ArrayList<>();
            route.add(start);

            List<Task> remaining = new ArrayList<>(tasks);
            remaining.remove(start);

            stack.push(
                    new RouteState(
                            route,
                            remaining,
                            0
                    )
            );
        }

        while (!stack.isEmpty()) {

            RouteState state = stack.pop();

            List<Task> currentRoute = state.route();
            List<Task> remaining = state.remaining();
            double currentDistance = state.distance();

            // COMPLETE ROUTE
            if (remaining.isEmpty()) {

                if (currentDistance < bestDistance[0]) {

                    bestDistance[0] = currentDistance;

                    bestRoute.clear();
                    bestRoute.addAll(currentRoute);
                }

                continue;
            }

            Task last = currentRoute.get(currentRoute.size() - 1);
            for (Task next : remaining) {

                double distance =
                        calculateWeight(last, next);

                double newDistance =
                        currentDistance + distance;

                // BRANCH & BOUND
                if (newDistance >= bestDistance[0]) {
                    continue;
                }

                List<Task> newRoute = new ArrayList<>(currentRoute);
                newRoute.add(next);
                List<Task> newRemaining = new ArrayList<>(remaining);
                newRemaining.remove(next);
                stack.push(new RouteState(newRoute, newRemaining, newDistance));
            }
        }
    }

    private double calculateWeight(Task a, Task b) {

        if(a == null || b == null)
            return 0;

        return googleAPIBoundary.getDistanceBetween(a, b);
    }

    @GetMapping("/CreatedEventsPage")
    public String openCreatedEventsPage(HttpSession session,
                                        Model model) {

        if (!isAuthenticated(session)) {
            return "redirect:/LoginPage";
        }

        Long userId = (Long) session.getAttribute("userId");

        List<Event> events =
                eventRepository.findByOrganizerId(userId);

        model.addAttribute("events", events);

        return "CreatedEventsPage";
    }

    @GetMapping("/events/edit/{id}")
    public String openEditEventPage(@PathVariable Long id,
                                    HttpSession session,
                                    Model model) {

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository
                .findByIdAndOrganizerId(id, userId)
                .orElseThrow(() ->
                        new RuntimeException("Event not found"));

        model.addAttribute("event", event);

        return "EventEditPage";
    }

    @PostMapping("/events/edit/{id}")
    public String saveEditedEvent(@PathVariable Long id,
                                  @ModelAttribute Event updatedEvent,
                                  HttpSession session) {

        if (!isAuthenticated(session)) {
            return "redirect:/LoginPage";
        }

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository
                .findByIdAndOrganizerId(id, userId)
                .orElseThrow(() ->
                        new RuntimeException("Event not found"));

        event.setName(updatedEvent.getName());
        event.setDescription(updatedEvent.getDescription());
        event.setStartDate(updatedEvent.getStartDate());
        event.setEndDate(updatedEvent.getEndDate());
        event.setThumbnail(updatedEvent.getThumbnail());

        eventRepository.save(event);

        return "redirect:/CreatedEventsPage";
    }

    @GetMapping("/events/{id}/participants")
    public String openEventParticipants(@PathVariable Long id,
                                            HttpSession session,
                                            Model model) {

        if (!isAuthenticated(session)) {
            return "redirect:/LoginPage";
        }

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository
                .findByIdAndOrganizerId(id, userId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        List<Registration> Participants = Participant.getAll(id);

        System.out.println(">>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>" + Participants.size());

        model.addAttribute("event", event);
        model.addAttribute("Participants", Participants);

        return "EventParticipantsListPage";
    }

    @GetMapping("/events/{id}/route")
    public String openRouteViewPage(@PathVariable Long id,
                                    HttpSession session,
                                    Model model) {

        if (!isAuthenticated(session)) {
            return "redirect:/LoginPage";
        }

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository
                .findByIdAndOrganizerId(id, userId)
                .orElseThrow(() ->
                        new RuntimeException("Event not found"));

        model.addAttribute("event", event);

        return "RouteViewPage";
    }
}