package kg.java.javaplatform.web;

import kg.java.javaplatform.user.Role;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Добавляет на каждую страницу роль вошедшего пользователя (для цветов оформления).
 */
@ControllerAdvice
public class SocialTheme {
    @ModelAttribute("sessionTheme")
    public String sessionTheme(Authentication auth) {
        if (auth == null) return "NEUTRAL";
        return auth.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5))
                .findFirst().orElse("NEUTRAL");
    }

    /** Название роли для интерфейса. Оставлено для совместимости — используйте {@link Role#getLabel()}. */
    public static String label(Role role) {
        return role.getLabel();
    }
}
