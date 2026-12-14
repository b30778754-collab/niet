package kg.java.javaplatform.user;

import jakarta.servlet.http.*;
import kg.java.javaplatform.web.SocialTheme;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
@RequestMapping("/profile/accounts")
public class AccountSwitchController {
    private static final String VERIFIED = AccountSwitchController.class.getName() + ".verified";
    private static final int LIMIT = 5;
    private final UserRepository users;
    private final UserDetailsService details;
    private final DaoAuthenticationProvider provider;
    private final HttpSessionSecurityContextRepository contexts = new HttpSessionSecurityContextRepository();
    private final HttpSessionCsrfTokenRepository tokens = new HttpSessionCsrfTokenRepository();

    public AccountSwitchController(UserRepository users, UserDetailsService details, PasswordEncoder passwords) {
        this.users = users;
        this.details = details;
        this.provider = new DaoAuthenticationProvider(details);
        this.provider.setPasswordEncoder(passwords);
    }

    public record Account(Long id, String name, String role, boolean active) {}

    @GetMapping
    public String accounts(Authentication current, HttpServletRequest request, Model model) {
        var linked = accountsOf(request.getSession(), current);
        var accounts = users.findByEmailIn(linked).stream()
                .map(user -> new Account(user.getId(), user.getFullName(),
                        SocialTheme.label(user.getRole()), current.getName().equals(user.getEmail())))
                .sorted(Comparator.comparing(Account::active).reversed().thenComparing(Account::name))
                .toList();
        model.addAttribute("screen", "accounts");
        model.addAttribute("accounts", accounts);
        return "account-switch";
    }

    @PostMapping("/add")
    public String add(@RequestParam String email, @RequestParam String password, Authentication current,
                      HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirect) {
        String login = email.strip().toLowerCase(Locale.ROOT);
        var linked = accountsOf(request.getSession(), current);
        if (!linked.contains(login) && linked.size() >= LIMIT) {
            redirect.addFlashAttribute("error", "Можно подключить до пяти аккаунтов.");
            return "redirect:/profile/accounts";
        }
        Authentication verified;
        try {
            verified = provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(login, password));
        } catch (org.springframework.security.core.AuthenticationException exception) {
            redirect.addFlashAttribute("error", "Проверь электронную почту и пароль аккаунта.");
            return "redirect:/profile/accounts";
        }
        linked.add(verified.getName());
        request.getSession().setAttribute(VERIFIED, linked);
        activate(verified, request, response);
        return "redirect:/profile";
    }

    @PostMapping("/switch")
    public String switchAccount(@RequestParam Long id, Authentication current, HttpServletRequest request,
                                HttpServletResponse response, RedirectAttributes redirect) {
        var linked = accountsOf(request.getSession(), current);
        var target = users.findById(id).filter(user -> linked.contains(user.getEmail()));
        if (target.isEmpty()) {
            redirect.addFlashAttribute("error", "Сначала подключи этот аккаунт с его паролем.");
            return "redirect:/profile/accounts";
        }
        if (!target.get().getEmail().equals(current.getName())) {
            var principal = details.loadUserByUsername(target.get().getEmail());
            request.getSession().setAttribute(VERIFIED, linked);
            activate(UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()),
                    request, response);
        }
        return "redirect:/profile";
    }

    @PostMapping("/remove")
    public String remove(@RequestParam Long id, Authentication current, HttpSession session) {
        var linked = accountsOf(session, current);
        users.findById(id).map(AppUser::getEmail).filter(email -> !email.equals(current.getName()))
                .ifPresent(linked::remove);
        session.setAttribute(VERIFIED, linked);
        return "redirect:/profile/accounts";
    }

    private void activate(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        if (authentication instanceof org.springframework.security.core.CredentialsContainer credentials) {
            credentials.eraseCredentials();
        }
        request.changeSessionId();
        tokens.saveToken(null, request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
    }

    private static Set<String> accountsOf(HttpSession session, Authentication current) {
        Set<String> result = new LinkedHashSet<>();
        if (session.getAttribute(VERIFIED) instanceof Set<?> values) {
            for (Object value : values) {
                if (value instanceof String email) result.add(email);
            }
        }
        result.add(current.getName());
        return result;
    }
}
