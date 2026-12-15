package kg.java.javaplatform.user;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import kg.java.javaplatform.media.SocialImage;

/**
 * Пользователь NIET: волонтёр, студент, организация или человек, которому нужна помощь.
 */
@Entity
@Table(name = "app_users", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 190)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Role role;

    @Column(length = 100)
    private String city;

    @Column(length = 160)
    private String specialization;

    @Column(length = 500)
    private String bio;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "avatar_id")
    private SocialImage avatar;

    /** Нужен JPA. */
    protected AppUser() {
    }

    public AppUser(String fullName, String email, String passwordHash, Role role,
                   String city, String specialization) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.city = city;
        this.specialization = specialization;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public String getCity() { return city; }
    public String getSpecialization() { return specialization; }
    public String getBio() { return bio; }
    public SocialImage getAvatar() { return avatar; }

    public void setAvatar(SocialImage avatar) {
        this.avatar = avatar;
    }

    public void updateProfile(String fullName, String city, String specialization, String bio) {
        this.fullName = fullName;
        this.city = city;
        this.specialization = specialization;
        this.bio = bio;
    }
}
