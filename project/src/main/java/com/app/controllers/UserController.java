package com.app.controllers;

import com.app.models.Application;
import com.app.models.User;
import com.app.repositories.ApplicationRepository;
import com.app.repositories.UserRepository;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpSession;

@Controller
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    // ============================================================
    // NAVIGATION & MAIN
    // ============================================================

    @GetMapping("/")
    public String requestLoginPage() {
        return "redirect:/login";
    }

    @GetMapping("/main")
    public String openMainPage(HttpSession session, Model model) {
        String userName = (String) session.getAttribute("userName");
        if (userName == null) return "redirect:/login";
        
        model.addAttribute("userName", userName);
        return "MainPage";
    }

    // ============================================================
    // LOGIN FLOW
    // ============================================================

    @GetMapping("/login")
    public String openLoginPage() {
        // 3. UserController - open() - LoginPage
        return "LoginPage";
    }

    // 5. LoginPage - validateUser() - UserController
    @PostMapping("/login")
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
            return "redirect:/main";
        } else {
            // 9. UserController - reply display error message - LoginPage
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password");
            return "redirect:/login";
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
        return "redirect:/login";
    }

    // ============================================================
    // REGISTRATION FLOW
    // ============================================================

    // 2. Login - requestRegisterPage() - UserController
    @GetMapping("/register")
    public String requestRegisterPage(Model model) {
        // 3. UserController - open() - RegisterPage
        model.addAttribute("user", new User());
        return "RegisterPage"; 
    }

    // 5. RegisterPage - checkValidation - UserController
    @PostMapping("/register")
    public String checkValidation(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        // 6. UserController - validate() - UserController
        String error = validate(user);
        
        if (error == null) {
            // 7. UserController - addUser() - User(entity)
            addUser(user);
            
            // 9. UserController - checkSelectedRole() - UserController
            if (user.getUserType() == User.UserType.organizer) {
                // 10. UserController - saveOrganizersRequest() - Application(entity)
                saveRoleApplication(user);
            }
            
            // 12. UserController - open() - LoginPage
            redirectAttributes.addFlashAttribute("successMessage", "Registration successful!");
            return "redirect:/login";
        } else {
            // 13. UserController - reply show error message - RegisterPage
            redirectAttributes.addFlashAttribute("errorMessage", error);
            return "redirect:/register";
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
    private void addUser(User user) {
        String hashedPassword = BCrypt.hashpw(user.getPassword(), BCrypt.gensalt());
        user.setPassword(hashedPassword);
        userRepository.save(user);
        // 8. User(entity) - reply success - UserController (Implicitly done by save)
    }

    // 10. UserController - saveRoleApplication() - Application(entity)
    private void saveRoleApplication(User user) {
        Application app = new Application(user);
        app.setApplicationType(user.getUserType().toString().toUpperCase() + "_REQUEST");
        applicationRepository.save(app);
        // 11. Application(entity) - reply success - UserController (Implicitly done by save)
    }
}
