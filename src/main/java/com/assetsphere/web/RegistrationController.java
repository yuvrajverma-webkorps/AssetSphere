package com.assetsphere.web;

import com.assetsphere.admin.DepartmentRepository;
import com.assetsphere.security.AuthService;
import com.assetsphere.security.AuthSessionService;
import com.assetsphere.security.RegistrationForm;
import com.assetsphere.security.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;

@Controller
public class RegistrationController {

    private final AuthService auth;

    private final DepartmentRepository departments;

    private final AuthSessionService sessions;

    private final UserRepository users;

    public RegistrationController(AuthService auth,
                                  DepartmentRepository departments,
                                  AuthSessionService sessions,
                                  UserRepository users) {
        this.auth = auth;
        this.departments = departments;
        this.sessions = sessions;
        this.users = users;
    }

    @GetMapping("/register")
    String register(Model m) {
        m.addAttribute("form", new RegistrationForm());
        m.addAttribute("departments", departments.findAll());
        return "register";
    }

    @PostMapping("/register")
    String create(@ModelAttribute("form") @jakarta.validation.Valid RegistrationForm form,
                  BindingResult errors,
                  Model model,
                  HttpServletRequest request,
                  HttpServletResponse response,
                  RedirectAttributes ra) {
        if (!errors.hasErrors()) try {
            String token = auth.register(form);
            var user = users.findByEmailIgnoreCase(form.getEmail()).orElseThrow();
            String refreshToken = sessions.issueRefresh(user.getId());
            var cookie = ResponseCookie.from("ASSETSPHERE_TOKEN",
                token).httpOnly(true).secure(request.isSecure()).sameSite("Strict").path("/").maxAge(Duration.ofHours(
                24)).build();
            response.addHeader("Set-Cookie", cookie.toString());
            var refreshCookie = ResponseCookie.from("ASSETSPHERE_REFRESH",
                refreshToken).httpOnly(true).secure(request.isSecure()).sameSite("Strict").path("/api/v1/auth").maxAge(
                Duration.ofDays(30)).build();
            response.addHeader("Set-Cookie", refreshCookie.toString());
            ra.addFlashAttribute("welcome", "Your Webkorps account is ready.");
            return "redirect:/workspace";
        } catch (RuntimeException ex) {
            model.addAttribute("registrationError", ex.getMessage());
        }
        model.addAttribute("departments", departments.findAll());
        return "register";
    }
}
