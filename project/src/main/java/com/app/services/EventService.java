package com.app.services;

import com.app.dto.EventDTO;
import com.app.dto.ReviewDTO;
import com.app.models.*;
import com.app.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EventService {

    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private OrganizerRepository organizerRepository;
    @Autowired
    private ParticipantRepository participantRepository;
    @Autowired
    private RegistrationRepository registrationRepository;

    // ----------------------------------------------------------------
    // 1. GET ALL EVENTS (for MainPage — Browse Events)
    // ----------------------------------------------------------------
    public List<EventDTO> getAllEvents() {
        return eventRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // 2. GET SINGLE EVENT BY ID (for EventInfoPage / RegisterToEventPage)
    // ----------------------------------------------------------------
    public EventDTO getEventData(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        return toDTO(event);
    }

    // ----------------------------------------------------------------
    // 3. GET RECOMMENDED EVENTS
    // ----------------------------------------------------------------
    public List<EventDTO> getRecommendedEvents() {
        return List.of();
    }

    // ----------------------------------------------------------------
    // 4. GET ORGANIZER REVIEWS (for EventInfoPage — View Organizer Reviews)
    // ----------------------------------------------------------------
    public List<ReviewDTO> getOrganizerReviews(Long organizerId) {
        return reviewRepository.findByRecipientOrganizerId(organizerId)
                .stream()
                .map(this::toReviewDTO)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // 5. CHECK IF PARTICIPANT IS FREE ON THE EVENT'S START DATE
    //
    // Called by UserController.checkUserOccupancy() — matches the sequence:
    // :UserController → :Participant: checkUserOccupancy()
    // :Participant → :UserController: occupancy
    //
    // Returns true if the participant has no other event on that day,
    // and the event itself is registerable.
    // ----------------------------------------------------------------
    public boolean isParticipantFree(Long participantId, Long eventId) {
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

    // ----------------------------------------------------------------
    // 6. REGISTER PARTICIPANT TO EVENT
    //
    // Called by UserController.participatesInEvent() — matches the sequence:
    // :UserController → :Participant: participatesInEvent()
    // :Participant → :UserController: participation
    //
    // At this point occupancy has already been verified by isParticipantFree().
    // ----------------------------------------------------------------
    public void registerToEvent(Long participantId, Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        Participant participant = participantRepository.findById(participantId)
                .orElseThrow(() -> new RuntimeException("Participant not found"));

        Registration registration = new Registration();
        registration.setEvent(event);
        registration.setParticipant(participant);

        registrationRepository.save(registration);
    }

    // ----------------------------------------------------------------
    // 7. FILTER OUT REGISTERED EVENTS
    // ----------------------------------------------------------------
    public List<EventDTO> filterOutRegisteredEvents(List<EventDTO> events, Long participantId) {
        List<Registration> registrations = registrationRepository.getParticipantOldEvents(participantId);
        Set<Long> registeredEventIds = registrations.stream()
                .filter(r -> r.getEvent() != null)
                .map(r -> r.getEvent().getId())
                .collect(Collectors.toSet());

        return events.stream()
                .filter(e -> !registeredEventIds.contains(e.getId()))
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // 8. GET REGISTERED EVENTS
    // ----------------------------------------------------------------
    public List<EventDTO> getRegisteredEvents(Long participantId) {
        return registrationRepository.getParticipantOldEvents(participantId).stream()
                .filter(r -> r.getEvent() != null)
                .map(r -> toDTO(r.getEvent()))
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // 9. CANCEL REGISTRATION
    // ----------------------------------------------------------------
    public void cancelRegistration(Long participantId, Long eventId) {
        Registration reg = registrationRepository.findByParticipantIdAndEventId(participantId, eventId)
                .orElseThrow(() -> new RuntimeException("Registration not found"));

        registrationRepository.delete(reg);
    }

    // ----------------------------------------------------------------
    // ----------------------------------------------------------------
    // 9. SCHEDULE GENERATION
    // ----------------------------------------------------------------
    public com.app.dto.ScheduleResponse generateSchedule(com.app.dto.ScheduleRequest request) {
        java.time.LocalDate start = request.getStartDate();
        java.time.LocalDate end = request.getEndDate();
        int n = request.getDuration() != null ? request.getDuration() : 1;

        // getUsers()
        List<Participant> participants = getUsers();
        // getEvents()
        List<Event> allEvents = getEvents();

        List<com.app.dto.ScheduleResponse.DayScore> dayScores = new java.util.ArrayList<>();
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

        com.app.dto.ScheduleResponse response = new com.app.dto.ScheduleResponse();
        response.setBestStartDate(bestStart);
        response.setBestEndDate(bestStart.plusDays(Math.max(0, n - 1)));
        response.setDays(dayScores);
        return response;
    }
    /// -----------------------------------------------------------
    /// Functions for shcedule generation
    ///  ----------------------------------------------------------
    private List<Participant> getUsers() {
        return participantRepository.findAll();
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
    private void saveDayRelevancyScore(List<com.app.dto.ScheduleResponse.DayScore> dayScores,
            LocalDate current, int score) {
        dayScores.add(new com.app.dto.ScheduleResponse.DayScore(current, score));
    }
    private int addNDaysScore(List<com.app.dto.ScheduleResponse.DayScore> dayScores, int startIndex,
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
    private LocalDate saveAsCurrentBestSchedule(List<com.app.dto.ScheduleResponse.DayScore> dayScores,
            int index) {
        return dayScores.get(index).getDate();
    }
    /// ---------------------------------------------------------------

    // HELPERS
    // ----------------------------------------------------------------
    private EventDTO toDTO(Event e) {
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
}