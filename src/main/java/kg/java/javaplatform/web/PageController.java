package kg.java.javaplatform.web;

import jakarta.validation.Valid;
import java.util.Locale;
import kg.java.javaplatform.user.AppUser;
import kg.java.javaplatform.user.RegistrationForm;
import kg.java.javaplatform.user.Role;
import kg.java.javaplatform.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Главная страница, вход и регистрация.
 */
@Controller
public class PageController {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public PageController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping("/")
    public String home(Authentication auth) {
        return auth == null ? "index" : "redirect:/feed";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RegistrationForm());
        }
        model.addAttribute("roles", Role.values());
        return "register";
    }

    @PostMapping("/register")
    public String create(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        model.addAttribute("roles", Role.values());

        String email = form.getEmail() == null ? "" : form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            errors.rejectValue("email", "exists", "Этот email уже зарегистрирован");
        }
        if (errors.hasErrors()) {
            return "register";
        }

        users.save(new AppUser(
                form.getFullName().trim(),
                email,
                encoder.encode(form.getPassword()),
                form.getRole(),
                blankToNull(form.getCity()),
                blankToNull(form.getSpecialization())));

        redirect.addFlashAttribute("registered", true);
        return "redirect:/login";
    }

    @GetMapping("/dashboard")
    public String route() {
        return "redirect:/feed";
    }

    @GetMapping("/dashboard/{type}")
    public String dashboard() {
        return "redirect:/profile";
    }

    /** Убирает пробелы по краям; пустую строку превращает в null. */
    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
