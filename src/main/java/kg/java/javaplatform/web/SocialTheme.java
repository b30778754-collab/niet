package kg.java.javaplatform.web;

import kg.java.javaplatform.user.Role;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@ControllerAdvice
public class SocialTheme {
    @ModelAttribute("sessionTheme")
    public String sessionTheme(Authentication auth) {
        if (auth == null) return "NEUTRAL";
        return auth.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5))
                .findFirst().orElse("NEUTRAL");
    }

    public static String label(Role role) {
        return switch (role) {
            case VOLUNTEER -> "Волонтёр";
            case ORGANIZATION -> "Компания / агентство";
            case HELP_SEEKER -> "Нужна помощь";
            case INTERNSHIP_STUDENT -> "Студент · стажировка";
            case PRACTICE_STUDENT -> "Студент · практика";
        };
    }
}
