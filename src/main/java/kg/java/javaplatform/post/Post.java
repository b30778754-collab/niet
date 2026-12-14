
package kg.java.javaplatform.post;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "kadam_posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String authorEmail;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected Post() {
    }

    public Post(String authorEmail, String content) {
        this.authorEmail = authorEmail;
        this.content = content;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "photo_id")
    private kg.java.javaplatform.media.SocialImage photo;

    public kg.java.javaplatform.media.SocialImage getPhoto() { return photo; }
    public void setPhoto(kg.java.javaplatform.media.SocialImage photo) { this.photo = photo; }
}
