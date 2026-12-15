package kg.java.javaplatform.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Данные формы регистрации.
 */
public class RegistrationForm {

    @NotBlank(message = "Введите имя или название")
    @Size(min = 2, max = 120, message = "Имя: от 2 до 120 символов")
    private String fullName;

    @NotBlank(message = "Введите электронную почту")
    @Email(message = "Проверьте адрес электронной почты")
    @Size(max = 190, message = "Слишком длинный адрес")
    private String email;

    @NotBlank(message = "Придумайте пароль")
    @Size(min = 8, max = 72, message = "Пароль: от 8 до 72 символов")
    private String password;

    @NotNull(message = "Выберите, кто вы")
    private Role role;

    @Size(max = 100, message = "Город: не более 100 символов")
    private String city;

    @Size(max = 160, message = "Сфера: не более 160 символов")
    private String specialization;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
}
