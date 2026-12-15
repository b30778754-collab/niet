package kg.java.javaplatform.config;

import kg.java.javaplatform.user.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Настройки входа и доступа к страницам.
 */
@Configuration
public class SecurityConfig {

    /** Страницы и файлы, которые открываются без входа в аккаунт. */
    private static final String[] PUBLIC_PATHS = {
            "/", "/register", "/login", "/error",
            "/css/**", "/js/**", "/images/**", "/fonts/**", "/favicon.ico"
    };

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmail(email)
                .map(user -> User.withUsername(user.getEmail())
                        .password(user.getPasswordHash())
                        .roles(user.getRole().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_PATHS).permitAll()
                .requestMatchers("/dashboard/organization").hasRole("ORGANIZATION")
                .requestMatchers("/dashboard/volunteer").hasRole("VOLUNTEER")
                .requestMatchers("/dashboard/student").hasAnyRole("INTERNSHIP_STUDENT", "PRACTICE_STUDENT")
                .requestMatchers("/dashboard/help").hasRole("HELP_SEEKER")
                .anyRequest().authenticated());

        http.formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/feed", true)
                .permitAll());

        http.logout(logout -> logout
                .logoutSuccessUrl("/?logout")
                .permitAll());

        return http.build();
    }
}
