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
import com.app.services.EventService;
import java.util.Map;

@Controller
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventService eventService;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ParticipantRepository participantRepository;

    @Autowired
    private OrganizerRepository organizerRepository;

    @Autowired
    private SupervisorRepository supervisorRepository;

    @Autowired
    private AdministratorRepository administratorRepository;

    // ============================================================
    // NAVIGATION & MAIN
    // ============================================================

    @GetMapping("/")
    public String requestLoginPage() {
        return "redirect:/LoginPage";
    }

    @GetMapping("/MainPage")
    public String openMainPage(HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        String userName = (String) session.getAttribute("userName");
        String userRole = (String) session.getAttribute("userRole");

        if (userName == null || userId == null) return "redirect:/LoginPage";
        
        // Ensure role-specific record exists (Lazy Initialization)
        ensureRoleRecordExists(userId, userRole);

        model.addAttribute("userName", userName);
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
        // 3. UserController - open() - LoginPage
        return "LoginPage";
    }

    // 5. LoginPage - validateUser() - UserController
    @PostMapping("/LoginPage")
    public String validateUser(@RequestParam String email, @RequestParam String password, 
                               HttpSession session, RedirectAttributes redirectAttributes) {
        // 6. UserController - checkUserInfo() - User(entity)
        User user = checkUserInfo(email, password);
        
        if (user != null) {
            // Store comprehensive user info in session for future use
            session.setAttribute("userId", user.getId());
            session.setAttribute("userName", user.getFirstName());
            session.setAttribute("userLastName", user.getLastName());
            session.setAttribute("userRole", user.getUserType().toString());
            session.setAttribute("userEmail", user.getEmail());
            
            // 8. UserController - open() - MainPage
            return "redirect:/MainPage";
        } else {
            // 9. UserController - reply display error message - LoginPage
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

    // 2. MainPage - logoutRequest() - UserController
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        // 3. UserController - open() - LoginPage
        return "redirect:/LoginPage";
    }

    // ============================================================
    // REGISTRATION FLOW
    // ============================================================

    // 2. Login - requestRegisterPage() - UserController
    @GetMapping("/RegisterPage")
    public String requestRegisterPage(Model model) {
        // 3. UserController - open() - RegisterPage
        model.addAttribute("user", new User());
        return "RegisterPage"; 
    }

    // 5. RegisterPage - checkValidation - UserController
    @PostMapping("/RegisterPage")
    @Transactional
    public String checkValidation(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        // 6. UserController - validate() - UserController
        String error = validate(user);
        
        if (error == null) {
            // 7. UserController - addUser() - User(entity)
            User savedUser = addUser(user);
            
            // 9. UserController - checkSelectedRole() - UserController
            if (savedUser.getUserType() == User.UserType.organizer) {
                // 10. UserController - saveOrganizersRequest() - Application(entity)
                saveRoleApplication(savedUser);
            }
            
            // 12. UserController - open() - LoginPage
            redirectAttributes.addFlashAttribute("successMessage", "Registration successful!");
            return "redirect:/LoginPage";
        } else {
            // 13. UserController - reply show error message - RegisterPage
            redirectAttributes.addFlashAttribute("errorMessage", error);
            return "redirect:/RegisterPage";
        }
    }

    // 6. UserController - validate() - UserController
    private String validate(User user) {
        if (user.getEmail() == null || user.getEmail().isEmpty()) return "Email is required";
        if (user.getPassword() == null || user.getPassword().length() < 6) return "Password must be at least 6 characters";
        if (userRepository.findByEmail(user.getEmail()).isPresent()) return "Email already in use";
        return null;
    }

    // 7. UserController - addUser() - User(entity)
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
        // 8. User(entity) - reply success - UserController (Implicitly done by save)
    }

    // 10. UserController - saveRoleApplication() - Application(entity)
    private void saveRoleApplication(User user) {
        Application app = new Application(user);
        applicationRepository.save(app);
        // 11. Application(entity) - reply success - UserController (Implicitly done by save)
    }

    // ============================================================
    // EVENT REGISTRATION
    // ============================================================
    @PostMapping("/api/user/events/{eventId}/register")
    @ResponseBody
    public ResponseEntity<?> registerToEvent(@PathVariable Long eventId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized. Please log in."));
        }

        if (userRole == null || !userRole.equalsIgnoreCase("participant")) {
            return ResponseEntity.status(403).body(Map.of("error", "Only participants can register for events."));
        }

        try {
            eventService.registerToEvent(userId, eventId);
            return ResponseEntity.ok(Map.of("success", true, "message", "Registration successful!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ============================================================
    // CANCEL REGISTRATION
    // ============================================================
    @DeleteMapping("/api/user/events/{eventId}/cancel")
    @ResponseBody
    public ResponseEntity<?> cancelRegistration(@PathVariable Long eventId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized. Please log in."));
        }

        if (userRole == null || !userRole.equalsIgnoreCase("participant")) {
            return ResponseEntity.status(403).body(Map.of("error", "Only participants can cancel registration."));
        }

        try {
            eventService.cancelRegistration(userId, eventId);
            return ResponseEntity.ok(Map.of("success", true, "message", "Registration cancelled successfully!"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
