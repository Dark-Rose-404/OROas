package com.app.controllers;

import com.app.models.*;
import com.app.dto.EventDTO;
import com.app.dto.ReviewDTO;
import com.app.dto.ScheduleRequest;
import com.app.dto.ScheduleResponse;
import com.app.models.Review;
import com.app.repositories.*;
import com.app.services.GoogleAPIBoundary;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.stream.Collectors;

@Controller
public class EventController {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private OrganizerRepository organizerRepository;

    @Autowired
    private ParticipantRepository participantRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private GoogleAPIBoundary googleAPIBoundary;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private OverseerRepository  overseerRepository;

    public record RoutePoint(
            Double x,
            Double y
    ) {}
    @Autowired
    private ParticipantRepository Participant;

    // ============================================================
    // HELPERS
    // ============================================================

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    // Matches Steps 3-5: getEvents() -> getAll() -> returns event list
    public List<EventDTO> getEvents(Long supervisorId) {
        List<Event> events = overseerRepository.findSupervisedEvents(supervisorId);
        return events.stream().map(this::toEventDTO).toList();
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
        draft.setThumbnail(formEvent.getThumbnail());

        if (formEvent.getStartDate() != null) {
            draft.setStartDate(formEvent.getStartDate());
        }
        if (formEvent.getEndDate() != null) {
            draft.setEndDate(formEvent.getEndDate());
        }
    }

    // ============================================================
    // VIEW ROUTES
    // ============================================================

    @GetMapping("/EventInfoPage")
    public String showEvent(@RequestParam Long eventId, Model model, HttpSession session) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        try {
            EventDTO event = fetchEventData(eventId);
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
            EventDTO event = fetchEventData(eventId);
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
                registeredEvents = fetchRegisteredEvents(userId);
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

    @GetMapping("/events/route")
    public String openRoutePageRestore(HttpSession session, Model model)
    {
        Event event = getDraftEvent(session);
        model.addAttribute("event", event);
        model.addAttribute("tasks", taskRepository.getUnused());

        return "RouteGenerationTaskListPage";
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
    public String generateRoute(
            @RequestParam(required = false) List<Long> taskIds,

            @RequestParam(required = false) String startAddress,
            @RequestParam(required = false) Double startCoordinateX,
            @RequestParam(required = false) Double startCoordinateY,

            @RequestParam(required = false) String endAddress,
            @RequestParam(required = false) Double endCoordinateX,
            @RequestParam(required = false) Double endCoordinateY,

            HttpSession session,
            Model model, RedirectAttributes redirectAttributes) {

        if(taskIds == null || taskIds.isEmpty())
        {
            redirectAttributes.addFlashAttribute("error", "You haven't selected any tasks");
            return "redirect:/events/route";
        }

        Event event = getDraftEvent(session);

        event.setStartAddress(startAddress);
        event.setEndAddress(endAddress);

        event.setStartCoordinateX(startCoordinateX);
        event.setStartCoordinateY(startCoordinateY);

        event.setEndCoordinateX(endCoordinateX);
        event.setEndCoordinateY(endCoordinateY);

        List<Task> tasks = taskRepository.findAllById(taskIds);
        List<Task> bestRoute = solveRoute(tasks, event);
        applyTaskOrder(event, bestRoute);

        session.setAttribute("eventDraft", event);

        model.addAttribute("event", event);
        model.addAttribute("tasks", event.getTasks());
        model.addAttribute("routePoints", buildRoutePoints(event));

        return "RouteGenerationPage";
    }

    @PostMapping("/events/route/update-order")
    public String updateTaskPositions(
            @RequestParam List<Long> taskIds,

            @RequestParam(required = false) String startAddress,
            @RequestParam(required = false) Double startCoordinateX,
            @RequestParam(required = false) Double startCoordinateY,

            @RequestParam(required = false) String endAddress,
            @RequestParam(required = false) Double endCoordinateX,
            @RequestParam(required = false) Double endCoordinateY,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Event event = getDraftEvent(session);

        event.setStartAddress(startAddress);
        event.setEndAddress(endAddress);

        event.setStartCoordinateX(startCoordinateX);
        event.setStartCoordinateY(startCoordinateY);

        event.setEndCoordinateX(endCoordinateX);
        event.setEndCoordinateY(endCoordinateY);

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
        model.addAttribute("routePoints", buildRoutePoints(event));

        redirectAttributes.addFlashAttribute("success", "Task order has been updated");

        return "RouteGenerationPage";
    }

    private List<RoutePoint> buildRoutePoints(Event event) {
        List<RoutePoint> points = new ArrayList<>();
        if (event.getStartCoordinateX() != null) {
            points.add(new RoutePoint(event.getStartCoordinateX(), event.getStartCoordinateY()));
        }
        for (Task t : event.getTasks()) {
            points.add(new RoutePoint(t.getCoordinateX(), t.getCoordinateY()));
        }
        if (event.getEndCoordinateX() != null) {
            points.add(new RoutePoint(event.getEndCoordinateX(), event.getEndCoordinateY()));
        }
        return points;
    }

    private void applyTaskOrder(Event event, List<Task> orderedTasks) {

        List<Task> normalized = new ArrayList<>();

        for (int i = 0; i < orderedTasks.size(); i++) {

            Task task = orderedTasks.get(i);
            task.setSequenceNumber(i + 1);
            normalized.add(task);
            taskRepository.save(task);
        }

        event.setTasks(normalized);
    }

    @GetMapping("/events/route/back")
    public String finishRoute() {
        return "redirect:/events/create";
    }

    @PostMapping("/events/schedule")
    public String openGenerateEventSchedulePage(@ModelAttribute Event formEvent,
                                                HttpSession session, Model model) {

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
    public ResponseEntity<ScheduleResponse> generateScheduleEndpoint(@RequestBody ScheduleRequest request) {

        return ResponseEntity.ok(
                generateSchedule(request)
        );
    }

    @PostMapping("/api/events/update-schedule-view")
    @ResponseBody
    public ResponseEntity<ScheduleResponse> updateSchedule(@RequestBody ScheduleRequest request) {

        if (request.getDuration() == null && request.getStartDate() != null
                && request.getEndDate() != null) {

            request.setDuration(
                    (int) ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1
            );
        }

        return ResponseEntity.ok(
                generateSchedule(request)
        );
    }

    // ----------------------------------------------------------------
    // SCHEDULE GENERATION
    // ----------------------------------------------------------------
    private ScheduleResponse generateSchedule(ScheduleRequest request) {
        java.time.LocalDate start = request.getStartDate();
        java.time.LocalDate end = request.getEndDate();
        int n = request.getDuration() != null ? request.getDuration() : 1;

        // getUsers()
        List<Participant> participants = getUsers();
        // getEvents()
        List<Event> allEvents = getEvents();

        List<ScheduleResponse.DayScore> dayScores = new java.util.ArrayList<>();
        java.time.LocalDate current = start;
        // Loop(AllDays)
        while (!current.isAfter(end)) {
            int score = 0;

            // Loop(AllUsers)
            for (Participant p : participants) {
                boolean isFree = false;
                if (p.getFreeDays() != null) {
                    // getUsersDays()
                    for (FreeDay fd : p.getFreeDays()) {
                        // checkIfUserIsFreeThisDay()
                        if (isUserFreeThisDay(fd, current)) {
                            isFree = true;
                            break;
                        }
                    }
                }
                // opt(free) { addToDaysRelevancyScore() }
                if (isFree)
                    score = addToDaysRelevancyScore(score);
            }

            // AllEvents()
            for (Event e : allEvents) {
                // checkIfEventIsHappeningThisDay()
                boolean isHappening = checkIfEventIsHappeningThisDay(e, current);
                // opt(not happening) { addToDaysRelevancyScore() }
                if (!isHappening) {
                    score = addToDaysRelevancyScore(score);
                }
            }

            // saveDayRelevancyScore()
            saveDayRelevancyScore(dayScores, current, score);
            current = current.plusDays(1);
        }

        // Find best sequence
        int maxScore = -1;
        java.time.LocalDate bestStart = start;

        if (dayScores.size() >= n) {
            // Loop(AllDays)
            for (int i = 0; i <= dayScores.size() - n; i++) {
                // AddNDaysScore()
                int currentWindowScore = addNDaysScore(dayScores, i, n);
                // checkIfScheduleIsBetter()
                if (isScheduleBetter(currentWindowScore, maxScore)) {
                    maxScore = currentWindowScore;
                    // opt(better) { saveAsCurrentBestSchedule() }
                    bestStart = saveAsCurrentBestSchedule(dayScores, i);
                }
            }
        }

        ScheduleResponse response = new ScheduleResponse();
        response.setBestStartDate(bestStart);
        response.setBestEndDate(bestStart.plusDays(Math.max(0, n - 1)));
        response.setDays(dayScores);
        return response;
    }

    /// -----------------------------------------------------------
    /// Functions for schedule generation
    ///  ----------------------------------------------------------
    private List<Participant> getUsers() {
        return Participant.findAll();
    }

    private List<Event> getEvents() {
        return eventRepository.findAll();
    }
    private boolean isUserFreeThisDay(FreeDay freeDay, LocalDate current) {
        return freeDay.getDate().equals(current);
    }
    private int addToDaysRelevancyScore(int score) {
        return score + 1;
    }
    private boolean checkIfEventIsHappeningThisDay(Event event, LocalDate current) {
        if (event.getStartDate() == null || event.getEndDate() == null) {
            return false;
        }
        return !current.isBefore(event.getStartDate()) && !current.isAfter(event.getEndDate());
    }
    private void saveDayRelevancyScore(List<ScheduleResponse.DayScore> dayScores,
            LocalDate current, int score) {
        dayScores.add(new ScheduleResponse.DayScore(current, score));
    }
    private int addNDaysScore(List<ScheduleResponse.DayScore> dayScores, int startIndex,
                              int duration) {
        int score = 0;
        for (int i = 0; i < duration; i++) {
            score += dayScores.get(startIndex + i).getScore();
        }
        return score;
    }
    private boolean isScheduleBetter(int currentWindowScore, int maxScore) {
        return currentWindowScore > maxScore;
    }
    private LocalDate saveAsCurrentBestSchedule(List<ScheduleResponse.DayScore> dayScores,
            int index) {
        return dayScores.get(index).getDate();
    }
    /// ---------------------------------------------------------------

    @PostMapping("/api/events/store-session-schedule")
    @ResponseBody
    public ResponseEntity<?> storeSessionSchedule(@RequestBody ScheduleRequest request, HttpSession session) {
        session.setAttribute("tempEventStartDate", request.getStartDate());
        session.setAttribute("tempEventEndDate", request.getEndDate());

        Event event = getDraftEvent(session);
        event.setStartDate(request.getStartDate());
        event.setEndDate(request.getEndDate());
        session.setAttribute("eventDraft", event);

        return ResponseEntity.ok().build();
    }


    @PostMapping("/events/create/final")
    public String createEvent(@ModelAttribute Event formEvent, HttpSession session,
                              RedirectAttributes redirectAttributes) {

        Event event = getDraftEvent(session);

        updateDraftEvent(event, formEvent);

        if (event.getStartDate() == null) {
            event.setStartDate((LocalDate) session.getAttribute("tempEventStartDate"));
        }
        if (event.getEndDate() == null) {
            event.setEndDate((LocalDate) session.getAttribute("tempEventEndDate"));
        }

        Long userId = (Long) session.getAttribute("userId");

        String error = validateEvent(event);
        if (error != null) {
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/events/create";
        }

        Organizer organizer = new Organizer();
        organizer.setId(userId);

        event.setOrganizer(organizer);
        event.setStatus(Event.EventStatus.not_started);

        List<Event> events = new ArrayList<>();
        events.add(event);

        eventRepository.createEvent(event);

        List<Task> tasks = event.getTasks();

        for (int i = 0; i < tasks.size(); i++) {

            Task task = tasks.get(i);
            task.setSequenceNumber(i + 1);
            task.setEvents(events);
            taskRepository.update(task);
        }

        session.removeAttribute("eventDraft");

        redirectAttributes.addFlashAttribute("success", "Succesfully created new event");
        return "redirect:/MainPage";
    }

    String validateEvent(Event event){

        if(event.getTasks() == null || event.getTasks().isEmpty())
            return "You haven't generated route";

        if(event.getStartDate() == null || event.getEndDate() == null)
            return "You haven't set event schedule";

        return null;
    }


    @GetMapping("/api/events")
    @ResponseBody
    public ResponseEntity<List<EventDTO>> getAllEvents(HttpSession session) {

        List<EventDTO> events = getAllEventDTOs();

        Long userId = (Long) session.getAttribute("userId");

        String userRole = (String) session.getAttribute("userRole");

        if (userId != null  && "participant".equalsIgnoreCase(userRole)) {
            events = filterOutRegisteredEvents(events, userId);
        }

        return ResponseEntity.ok(events);
    }

    @GetMapping("/api/events/{id}")
    @ResponseBody
    public ResponseEntity<?> getEventData(@PathVariable Long id) {

        try {

            EventDTO event = fetchEventData(id);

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

        List<EventDTO> events = getRecommendedEventDTOs();

        Long userId = (Long) session.getAttribute("userId");

        String userRole = (String) session.getAttribute("userRole");

        if (userId != null
                && "participant".equalsIgnoreCase(userRole)) {

            events = filterOutRegisteredEvents(events, userId);
        }

        return ResponseEntity.ok(events);
    }

    @GetMapping("/api/events/{id}/organizer/reviews")
    @ResponseBody
    public ResponseEntity<?> getOrganizerReviews(@PathVariable Long id) {

        try {

            EventDTO event = fetchEventData(id);

            if (event.getOrganizerId() == null) {
                return ResponseEntity.ok(List.of());
            }

            List<ReviewDTO> reviews =
                    fetchOrganizerReviews(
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
                    fetchRegisteredEvents(userId);

            return ResponseEntity.ok(events);

        } catch (RuntimeException e) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    private List<Task> solveRoute(List<Task> tasks,
                                  Event event) {

        double[] bestDistance = {Double.MAX_VALUE};

        List<Task> bestRoute =
                getRouteWithGreedy(tasks, bestDistance, event);

        getRouteWithBranchAndBounds(
                tasks,
                bestRoute,
                bestDistance,
                event
        );

        return bestRoute;
    }

    private List<Task> getRouteWithGreedy(List<Task> tasks,
                                          double[] bestDistance,
                                          Event event) {

        List<Task> notUsed = new ArrayList<>(tasks);

        List<Task> route = new ArrayList<>();

        double total = 0;

        RoutePoint currentPoint = new RoutePoint(
                event.getStartCoordinateX(),
                event.getStartCoordinateY()
        );

        while (!notUsed.isEmpty()) {

            TaskWeight result =
                    chooseTaskWithLowestWeight(
                            currentPoint,
                            notUsed
                    );

            notUsed.remove(result.task());

            route.add(result.task());

            total += result.weight();

            currentPoint = new RoutePoint(
                    result.task().getCoordinateX(),
                    result.task().getCoordinateY()
            );
        }

        // END DISTANCE
        if (!route.isEmpty()) {

            Task last = route.get(route.size() - 1);

            total += calculateWeight(
                    new RoutePoint(
                            last.getCoordinateX(),
                            last.getCoordinateY()
                    ),
                    new RoutePoint(
                            event.getEndCoordinateX(),
                            event.getEndCoordinateY()
                    )
            );
        }

        bestDistance[0] = total;

        return route;
    }

    public record TaskWeight(
            Task task,
            double weight
    ) {}

    private TaskWeight chooseTaskWithLowestWeight(
            RoutePoint previous,
            List<Task> tasks
    ) {

        Task bestTask = null;

        double bestWeight = Double.MAX_VALUE;

        for (Task task : tasks) {

            double weight = calculateWeight(
                    previous,
                    new RoutePoint(
                            task.getCoordinateX(),
                            task.getCoordinateY()
                    )
            );

            if (weight < bestWeight) {

                bestTask = task;
                bestWeight = weight;
            }
        }

        return new TaskWeight(bestTask, bestWeight);
    }

    private record RouteState(
            List<Task> route,
            List<Task> remaining,
            double distance
    ) {}

    private void getRouteWithBranchAndBounds(
            List<Task> tasks,
            List<Task> bestRoute,
            double[] bestDistance,
            Event event
    ) {

        RoutePoint start = new RoutePoint(
                event.getStartCoordinateX(),
                event.getStartCoordinateY()
        );

        RoutePoint end = new RoutePoint(
                event.getEndCoordinateX(),
                event.getEndCoordinateY()
        );

        Stack<RouteState> stack = new Stack<>();

        for (Task startTask : tasks) {

            List<Task> route = new ArrayList<>();
            route.add(startTask);

            List<Task> remaining = new ArrayList<>(tasks);
            remaining.remove(startTask);

            double initialDistance =
                    calculateWeight(
                            start,
                            new RoutePoint(
                                    startTask.getCoordinateX(),
                                    startTask.getCoordinateY()
                            )
                    );

            stack.push(
                    new RouteState(
                            route,
                            remaining,
                            initialDistance
                    )
            );
        }

        while (!stack.isEmpty()) {

            RouteState state = stack.pop();

            List<Task> currentRoute = state.route();
            List<Task> remaining = state.remaining();

            double currentDistance = state.distance();

            if (remaining.isEmpty()) {

                Task lastTask =
                        currentRoute.get(currentRoute.size() - 1);

                double finalDistance =
                        currentDistance
                                + calculateWeight(
                                new RoutePoint(
                                        lastTask.getCoordinateX(),
                                        lastTask.getCoordinateY()
                                ),
                                end
                        );

                if (finalDistance < bestDistance[0]) {

                    bestDistance[0] = finalDistance;

                    bestRoute.clear();

                    bestRoute.addAll(currentRoute);
                }

                continue;
            }

            Task last =
                    currentRoute.get(currentRoute.size() - 1);

            for (Task next : remaining) {

                double distance =
                        calculateWeight(last, next);

                double newDistance =
                        currentDistance + distance;

                if (newDistance >= bestDistance[0]) {
                    continue;
                }

                List<Task> newRoute =
                        new ArrayList<>(currentRoute);

                newRoute.add(next);

                List<Task> newRemaining =
                        new ArrayList<>(remaining);

                newRemaining.remove(next);

                stack.push(
                        new RouteState(
                                newRoute,
                                newRemaining,
                                newDistance
                        )
                );
            }
        }
    }

    private double calculateWeight(Task a,
                                   Task b) {

        if (a == null || b == null) {
            return 0;
        }

        double weight = googleAPIBoundary.getDistanceBetween(
                a.getCoordinateX(),
                a.getCoordinateY(),
                b.getCoordinateX(),
                b.getCoordinateY()
        );

        if(a.getCategory().equals(b.getCategory()))
            weight += 2000;

        return weight;
    }

    private double calculateWeight(RoutePoint a,
                                   RoutePoint b) {

        if (a == null || b == null) {
            return 0;
        }

        if (a.x() == null || a.y() == null
                || b.x() == null || b.y() == null) {

            return 0;
        }

        return googleAPIBoundary.getDistanceBetween(
                a.x(),
                a.y(),
                b.x(),
                b.y()
        );
    }

    @GetMapping("/CreatedEventsPage")
    public String openCreatedEvents(HttpSession session, Model model) {

        if (!isAuthenticated(session)) {
            return "redirect:/LoginPage";
        }

        Long userId = (Long) session.getAttribute("userId");

        List<Event> events = eventRepository.getOrganizersEvents(userId);

        model.addAttribute("events", events);

        return "CreatedEventsPage";
    }

    @GetMapping("/events/edit/{id}")
    public String openEventEdit(@PathVariable Long id, HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository.get(id, userId).orElseThrow(() ->
                        new RuntimeException("Event not found"));

        model.addAttribute("event", event);

        return "EventEditPage";
    }

    @Transactional
    @PostMapping("/events/edit/{id}")
    public String submitChanges(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(required = false) String thumbnail,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository.get(id, userId).orElseThrow();
        event.setName(name);
        event.setStartDate(LocalDate.parse(startDate));
        event.setEndDate(LocalDate.parse(endDate));
        event.setThumbnail(thumbnail);

        String error = validateEvent(event);
        if(error != null)
        {
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/events/edit/" + id;
        }

        eventRepository.save(event);

        redirectAttributes.addFlashAttribute("success", "Changes saved successfully");
        return "/CreatedEventsPage";
    }

    @GetMapping("/events/{id}/participants")
    public String openEventParticipants(@PathVariable Long id, HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository.get(id, userId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        List<Registration> participants = Participant.getAll(id);

        for (Registration reg : participants) {
            if (reg.getGroup() == null) {
                groupMemberRepository.findByParticipantIdAndEventId(reg.getParticipant().getId(), id)
                        .ifPresent(gm -> {
                            reg.setGroup(gm.getGroup());
                            registrationRepository.save(reg);
                        });
            }
        }

        model.addAttribute("event", event);
        model.addAttribute("Participants", participants);

        return "EventParticipantsListPage";
    }

    @GetMapping("/events/{id}/route")
    public String openRouteView(@PathVariable Long id, HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("userId");

        Event event = eventRepository.get(id, userId).orElseThrow(() ->
                new RuntimeException("Event not found"));

        // 1. Build the direct, orderly route point collection
        List<RoutePoint> points = new ArrayList<>();

        if (event.getStartCoordinateX() != null) {
            points.add(new RoutePoint(
                    event.getStartCoordinateX(),
                    event.getStartCoordinateY()
            ));
        }

        for (Task t : event.getTasks()) {
            if (t.getCoordinateX() != null && t.getCoordinateY() != null) {
                points.add(new RoutePoint(t.getCoordinateX(), t.getCoordinateY()));
            }
        }

        if (event.getEndCoordinateX() != null) {
            points.add(new RoutePoint(
                    event.getEndCoordinateX(),
                    event.getEndCoordinateY()
            ));
        }

        // 2. Add properties to model context
        model.addAttribute("event", event);
        model.addAttribute("routePoints", points); // This maps identically to RouteGeneration

        return "RouteViewPage";
    }

    // ============================================================
    // INLINED FROM EventService
    // ============================================================

    private List<EventDTO> getAllEventDTOs() {
        return eventRepository.findAll()
                .stream()
                .map(this::toEventDTO)
                .collect(Collectors.toList());
    }

    EventDTO fetchEventData(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        return toEventDTO(event);
    }

    private List<EventDTO> getRecommendedEventDTOs() {
        return List.of();
    }

    private List<ReviewDTO> fetchOrganizerReviews(Long organizerId) {
        return reviewRepository.findByRecipientOrganizerId(organizerId)
                .stream()
                .map(this::toReviewDTO)
                .collect(Collectors.toList());
    }

    boolean isParticipantFree(Long participantId, Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        if (!participantRepository.existsById(participantId)) {
            throw new RuntimeException("Participant not found");
        }

        if (event.getStatus() != Event.EventStatus.not_started) {
            return false;
        }

        if (registrationRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
            return false;
        }

        if (event.getStartDate() != null) {
            List<Registration> existing = registrationRepository.getParticipantOldEvents(participantId);
            for (Registration reg : existing) {
                if (reg.getEvent() != null
                        && event.getStartDate().equals(reg.getEvent().getStartDate())) {
                    return false;
                }
            }
        }

        return true;
    }

    void registerToEvent(Long participantId, Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        Participant participant = participantRepository.findById(participantId)
                .orElseThrow(() -> new RuntimeException("Participant not found"));

        Registration registration = new Registration();
        registration.setEvent(event);
        registration.setParticipant(participant);

        registrationRepository.save(registration);
    }

    private List<EventDTO> filterOutRegisteredEvents(List<EventDTO> events, Long participantId) {
        List<Registration> registrations = registrationRepository.getParticipantOldEvents(participantId);
        Set<Long> registeredEventIds = registrations.stream()
                .filter(r -> r.getEvent() != null)
                .map(r -> r.getEvent().getId())
                .collect(Collectors.toSet());

        return events.stream()
                .filter(e -> !registeredEventIds.contains(e.getId()))
                .collect(Collectors.toList());
    }

    List<EventDTO> fetchRegisteredEvents(Long participantId) {
        return registrationRepository.getParticipantOldEvents(participantId).stream()
                .filter(r -> r.getEvent() != null)
                .map(r -> toEventDTO(r.getEvent()))
                .collect(Collectors.toList());
    }

    void cancelRegistration(Long participantId, Long eventId) {
        Registration reg = registrationRepository.findByParticipantIdAndEventId(participantId, eventId)
                .orElseThrow(() -> new RuntimeException("Registration not found"));

        registrationRepository.delete(reg);
    }

    private EventDTO toEventDTO(Event e) {
        EventDTO dto = new EventDTO();
        dto.setId(e.getId());
        dto.setName(e.getName());
        dto.setDescription(e.getDescription());
        dto.setStartDate(e.getStartDate());
        dto.setEndDate(e.getEndDate());
        dto.setStartAddress(e.getStartAddress());
        dto.setEndAddress(e.getEndAddress());
        dto.setStatus(e.getStatus() != null ? e.getStatus().name() : null);
        dto.setThumbnail(e.getThumbnail());

        if (e.getOrganizer() != null) {
            Organizer org = e.getOrganizer();
            dto.setOrganizerId(org.getId());
            dto.setOrganizerName(org.getFullName());
            dto.setOrganizerRating(org.getRating());
        }

        return dto;
    }

    private ReviewDTO toReviewDTO(Review r) {
        ReviewDTO dto = new ReviewDTO();
        dto.setId(r.getId());
        dto.setTitle(r.getTitle());
        dto.setDetailedText(r.getDetailedText());
        dto.setRating(r.getRating());
        if (r.getAuthor() != null) {
            dto.setAuthorId(r.getAuthor().getId());
            dto.setAuthorFullName(r.getAuthor().getFullName());
        }
        if (r.getRecipientOrganizer() != null) {
            dto.setRecipientOrganizerId(r.getRecipientOrganizer().getId());
        }
        return dto;
    }

    @GetMapping("/api/places/search")
    @ResponseBody
    public List<Map<String, Object>> searchPlaces(
            @RequestParam String q) {

        return googleAPIBoundary.searchPlaces(q);
    }

    @GetMapping("/api/places/details")
    @ResponseBody
    public Map<String, Object> getPlaceDetails(
            @RequestParam String placeId) {

        return googleAPIBoundary.getPlaceDetails(placeId);
    }

    @PostMapping("/api/route/directions")
    @ResponseBody
    public ResponseEntity<?> getRouteDirections(@RequestBody List<RoutePoint> points) {

        return ResponseEntity.ok(
                googleAPIBoundary.getDirections(points)
        );
    }

    @GetMapping("/api/events/{id}/route-view")
    @ResponseBody
    public List<RoutePoint> getRouteView(@PathVariable Long id) {

        Event event = eventRepository.get(id, null)
                .orElseThrow();

        List<RoutePoint> points = new ArrayList<>();

        if (event.getStartCoordinateX() != null) {
            points.add(new RoutePoint(
                    event.getStartCoordinateX(),
                    event.getStartCoordinateY()
            ));
        }

        for (Task t : event.getTasks()) {
            points.add(new RoutePoint(t.getCoordinateX(), t.getCoordinateY()));
        }

        if (event.getEndCoordinateX() != null) {
            points.add(new RoutePoint(
                    event.getEndCoordinateX(),
                    event.getEndCoordinateY()
            ));
        }

        return points;
    }
}