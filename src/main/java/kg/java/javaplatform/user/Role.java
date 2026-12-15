package kg.java.javaplatform.user;

/**
 * Роль участника NIET. Название роли для интерфейса хранится здесь,
 * чтобы не повторять его в шаблонах и контроллерах.
 */
public enum Role {
    VOLUNTEER("Волонтёр"),
    INTERNSHIP_STUDENT("Студент · стажировка"),
    PRACTICE_STUDENT("Студент · практика"),
    ORGANIZATION("Компания / организация"),
    HELP_SEEKER("Нужна помощь");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    /** Название роли для показа пользователю. */
    public String getLabel() {
        return label;
    }
}
