package com.app.controllers;

import com.app.models.*;
import com.app.repositories.*;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpSession;
import com.app.controllers.EventController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventController eventController;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ParticipantRepository participantRepository;

    @Autowired
    private OrganizerRepository organizerRepository;

    @Autowired
    private OverseerRepository supervisorRepository;

    @Autowired
    private AdministratorRepository administratorRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private EventRepository eventRepository;
    // ============================================================
    // NAVIGATION & MAIN
    // ============================================================

    @GetMapping("/")
    public String requestLoginPage() {
        return "redirect:/LoginPage";
    }



    // -------------------------------------------------------------------------
// DIAGRAM: Sukurti grupę (Create Group View Phase)
// FIXED: Maps Event entities to clean EventDTOs to prevent Hibernate Proxy crash
// -------------------------------------------------------------------------
    @GetMapping("/api/users/future-events")
    @ResponseBody
    public ResponseEntity<?> getFutureEvents(HttpSession session) {
        Long participantId = (Long) session.getAttribute("userId");
        if (participantId == null) return ResponseEntity.status(401).body("Unauthorized");

        List<Registration> userRegistrations = registrationRepository.findByParticipantId(participantId);

        // Map the lazy Event entities directly into clean EventDTO objects
        List<com.app.dto.EventDTO> filteredEventDTOs = userRegistrations.stream()
                .map(Registration::getEvent)
                .filter(event -> event != null && event.getStatus() == Event.EventStatus.not_started)
                .filter(event -> !groupMemberRepository.existsByParticipantIdAndEventId(participantId, event.getId()))
                .map(event -> {
                    com.app.dto.EventDTO dto = new com.app.dto.EventDTO();
                    dto.setId(event.getId());
                    dto.setName(event.getName());
                    dto.setDescription(event.getDescription());
                    dto.setStartDate(event.getStartDate());
                    dto.setEndDate(event.getEndDate());
                    dto.setStartAddress(event.getStartAddress());
                    dto.setEndAddress(event.getEndAddress());
                    if (event.getStatus() != null) {
                        dto.setStatus(event.getStatus().name());
                    }
                    dto.setThumbnail(event.getThumbnail());
                    if (event.getOrganizer() != null) {
                        dto.setOrganizerId(event.getOrganizer().getId());
                    }
                    return dto;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(filteredEventDTOs);
    }

    // Steps 9-12: displayParticipants() -> get() -> available target user profiles
    @GetMapping("/api/users/events/{eventId}/available-participants")
    @ResponseBody
    public ResponseEntity<?> getEventParticipants(@PathVariable Long eventId) {
        var dtos = participantRepository.getParticipantsWithoutGroup(eventId)
                .stream()
                .map(p -> {
                    com.app.dto.GroupMemberDTO dto = new com.app.dto.GroupMemberDTO();
                    dto.setParticipantId(p.getId());
                    dto.setFullName(p.getFullName());
                    dto.setEmail(p.getEmail());
                    dto.setRating(p.getRating());
                    return dto;
                }).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/MainPage")
    public String openMainPage(HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        String userName = (String) session.getAttribute("userName");
        String userRole = (String) session.getAttribute("userRole");

        if (userName == null || userId == null) return "redirect:/LoginPage";

        ensureRoleRecordExists(userId, userRole);

        model.addAttribute("userName", userName);
        model.addAttribute("userRole", userRole);
        return "MainPage";
    }

    private void ensureRoleRecordExists(Long userId, String role) {
        if (role == null) return;
        role = role.toLowerCase();

        User baseUser = userRepository.findById(userId).orElse(null);
        if (baseUser == null) return;

        switch (role) {
            case "participant":
                if (participantRepository.findById(userId).isEmpty()) {
                    Participant p = new Participant();
                    copyUserFields(baseUser, p);
                    p.setRating(0.0);
                    participantRepository.save(p);
                }
                break;
            case "organizer":
                if (organizerRepository.findById(userId).isEmpty()) {
                    Organizer o = new Organizer();
                    copyUserFields(baseUser, o);
                    o.setRating(0.0);
                    organizerRepository.save(o);
                }
                break;
            case "supervisor":
                if (supervisorRepository.findById(userId).isEmpty()) {
                    Supervisor s = new Supervisor();
                    copyUserFields(baseUser, s);
                    supervisorRepository.save(s);
                }
                break;
            case "administrator":
                if (administratorRepository.findById(userId).isEmpty()) {
                    Administrator a = new Administrator();
                    copyUserFields(baseUser, a);
                    administratorRepository.save(a);
                }
                break;
        }
    }

    private void copyUserFields(User source, User target) {
        target.setId(source.getId());
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
        target.setEmail(source.getEmail());
        target.setPassword(source.getPassword());
        target.setUserType(source.getUserType());
        target.setRegistrationDate(source.getRegistrationDate());
        target.setPhoneNumber(source.getPhoneNumber());
        target.setGender(source.getGender());
        target.setDateOfBirth(source.getDateOfBirth());
    }

    @GetMapping("/ProfilePage")
    public String openProfilePage(HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return "redirect:/LoginPage";

        model.addAttribute("userName", session.getAttribute("userName"));
        model.addAttribute("userLastName", session.getAttribute("userLastName"));
        model.addAttribute("userEmail", session.getAttribute("userEmail"));
        model.addAttribute("userRole", session.getAttribute("userRole"));

        return "ProfilePage";
    }

    // ============================================================
    // LOGIN FLOW
    // ============================================================

    @GetMapping("/LoginPage")
    public String openLoginPage() {
        return "LoginPage";
    }

    @PostMapping("/LoginPage")
    public String validateUser(@RequestParam String email, @RequestParam String password,
                               HttpSession session, RedirectAttributes redirectAttributes) {
        User user = checkUserInfo(email, password);

        if (user != null) {
            session.setAttribute("userId", user.getId());
            session.setAttribute("userName", user.getFirstName());
            session.setAttribute("userLastName", user.getLastName());
            session.setAttribute("userRole", user.getUserType().toString());
            session.setAttribute("userEmail", user.getEmail());
            return "redirect:/MainPage";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password");
            return "redirect:/LoginPage";
        }
    }

    private User checkUserInfo(String email, String password) {
        return userRepository.findByEmail(email)
                .filter(u -> BCrypt.checkpw(password, u.getPassword()))
                .orElse(null);
    }

    // ============================================================
    // LOGOUT FLOW
    // ============================================================

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/LoginPage";
    }

    // ============================================================
    // REGISTRATION FLOW
    // ============================================================

    @GetMapping("/RegisterPage")
    public String requestRegisterPage(Model model) {
        model.addAttribute("user", new User());
        return "RegisterPage";
    }

    @PostMapping("/RegisterPage")
    @Transactional
    public String checkValidation(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        String error = validate(user);

        if (error == null) {
            User savedUser = addUser(user);

            if (savedUser.getUserType() == User.UserType.organizer) {
                saveRoleApplication(savedUser);
            }

            redirectAttributes.addFlashAttribute("successMessage", "Registration successful!");
            return "redirect:/LoginPage";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", error);
            return "redirect:/RegisterPage";
        }
    }

    private String validate(User user) {
        if (user.getEmail() == null || user.getEmail().isEmpty()) return "Email is required";
        if (user.getPassword() == null || user.getPassword().length() < 6) return "Password must be at least 6 characters";
        if (userRepository.findByEmail(user.getEmail()).isPresent()) return "Email already in use";
        return null;
    }

    private User addUser(User user) {
        String hashedPassword = BCrypt.hashpw(user.getPassword(), BCrypt.gensalt());
        user.setPassword(hashedPassword);

        User userToSave;
        switch (user.getUserType()) {
            case participant:
                Participant p = new Participant();
                copyUserFields(user, p);
                p.setRating(0.0);
                userToSave = p;
                break;
            case organizer:
                Organizer o = new Organizer();
                copyUserFields(user, o);
                o.setRating(0.0);
                userToSave = o;
                break;
            case supervisor:
                Supervisor s = new Supervisor();
                copyUserFields(user, s);
                userToSave = s;
                break;
            case administrator:
                Administrator a = new Administrator();
                copyUserFields(user, a);
                userToSave = a;
                break;
            default:
                userToSave = user;
        }

        return userRepository.save(userToSave);
    }

    private void saveRoleApplication(User user) {
        Application app = new Application(user);
        applicationRepository.save(app);
    }

    // ============================================================
    // EVENT REGISTRATION
    // ============================================================

    // ----------------------------------------------------------------
    // USE CASE: Registruotis į renginį (Register to Event) — confirm
    // POST /api/user/events/{eventId}/register
    //
    // Sequence: :Participant → :RegisterToEventPage: confirmRegistration()
    //           → :RegisterToEventPage → :UserController: checkOccupancy()
    //           → :UserController → :Participant: checkUserOccupancy()
    //           → :Participant → :UserController: occupancy
    //           alt [participant is free on that day]
    //             → :UserController → :Participant: participatesInEvent()
    //             → :Participant → :UserController: participation
    //             → :UserController → :MainPage: open()
    //             → :MainPage → :Participant: showSuccessMessage()
    //           alt [participant is not free on that day]
    //             → :UserController → :MainPage: open()
    //             → :MainPage → :Participant: showFailureMessage()
    // ----------------------------------------------------------------
    @PostMapping("/api/user/events/{eventId}/register")
    @ResponseBody
    public ResponseEntity<?> checkOccupancy(@PathVariable Long eventId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized. Please log in."));
        }

        if (userRole == null || !userRole.equalsIgnoreCase("participant")) {
            return ResponseEntity.status(403).body(Map.of("error", "Only participants can register for events."));
        }

        // :UserController → :Participant: checkUserOccupancy()
        // :Participant → :UserController: occupancy
        boolean isFree = checkUserOccupancy(userId, eventId);

        if (isFree) {
            // alt [participant is free on that day]

            // :UserController → :Participant: participatesInEvent()
            // :Participant → :UserController: participation
            participatesInEvent(userId, eventId);

            // :UserController → :MainPage: open()
            // :MainPage → :Participant: showSuccessMessage()
            return ResponseEntity.ok(Map.of("success", true, "message", "Registration successful!"));
        } else {
            // alt [participant is not free on that day]

            // :UserController → :MainPage: open()
            // :MainPage → :Participant: showFailureMessage()
            return ResponseEntity.badRequest().body(Map.of("error", "Registration failed: you are already busy on that day."));
        }
    }

    // :UserController → :Participant: checkUserOccupancy()
    // Checks whether the participant is free on the event's start date.
    private boolean checkUserOccupancy(Long participantId, Long eventId) {
        return eventController.isParticipantFree(participantId, eventId);
    }

    // :UserController → :Participant: participatesInEvent()
    // Saves the registration — the participant now participates in the event.
    private void participatesInEvent(Long participantId, Long eventId) {
        eventController.registerToEvent(participantId, eventId);
    }

    // ============================================================
    // CANCEL PARTICIPATION
    // ============================================================

    // ----------------------------------------------------------------
    // USE CASE: Atšaukti dalyvavimą renginyje (Cancel Participation)
    // DELETE /api/user/events/{eventId}/cancel
    //
    // Sequence: :Participant → :RegisteredEventsPage: cancelParticipation()
    //           → :RegisteredEventsPage → :Participant: Show ConfirmScreen
    //           alt [Wants to confirm]
    //             → :Participant → :RegisteredEventsPage: confirmCancellation()
    //             → :RegisteredEventsPage → :UserController: removeParticipant()
    //             → :UserController → :Participant: removeParticipant()
    //             → :Participant → :UserController: removed
    //             → :UserController → :Registration: removeRegistration()
    //             → :Registration → :UserController: removed
    //             → :UserController → :RegisteredEventsPage: participantDeleted
    //             → :RegisteredEventsPage → :Participant: hideConfirmScreen
    //           alt [Wants to cancel]
    //             → :Participant → :RegisteredEventsPage: cancelCancellation()
    //             → :RegisteredEventsPage → :Participant: hideConfirmScreen
    // ----------------------------------------------------------------
    @DeleteMapping("/api/user/events/{eventId}/cancel")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> removeParticipant(@PathVariable Long eventId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized. Please log in."));
        }

        if (userRole == null || !userRole.equalsIgnoreCase("participant")) {
            return ResponseEntity.status(403).body(Map.of("error", "Only participants can cancel participation."));
        }

        try {
            // :UserController → :Participant: removeParticipant()
            // :Participant → :UserController: removed
            Participant participant = removeParticipant(userId);

            // :UserController → :Registration: removeRegistration()
            // :Registration → :UserController: removed
            removeRegistration(participant.getId(), eventId);

            // :UserController → :RegisteredEventsPage: participantDeleted
            return ResponseEntity.ok(Map.of("participantDeleted", true, "message", "Participation cancelled successfully!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // :UserController → :Participant: removeParticipant()
    private Participant removeParticipant(Long userId) {
        return participantRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Participant not found"));
    }

    // :UserController → :Registration: removeRegistration()
    private void removeRegistration(Long participantId, Long eventId) {
        eventController.cancelRegistration(participantId, eventId);
    }
}