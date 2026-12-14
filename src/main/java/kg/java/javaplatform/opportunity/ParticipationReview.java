package kg.java.javaplatform.opportunity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "niet_participation_reviews", uniqueConstraints =
        @UniqueConstraint(columnNames = {"application_id", "author_id"}))
public class ParticipationReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "application_id", nullable = false)
    private Long applicationId;
    @Column(name = "author_id", nullable = false)
    private Long authorId;
    @Column(nullable = false)
    private Long recipientId;
    @Column(nullable = false)
    private int stars;
    @Column(nullable = false, length = 1000)
    private String comment;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected ParticipationReview() {}

    ParticipationReview(Long applicationId, Long authorId, Long recipientId, int stars, String comment) {
        this.applicationId = applicationId;
        this.authorId = authorId;
        this.recipientId = recipientId;
        this.stars = stars;
        this.comment = comment;
        this.createdAt = LocalDateTime.now();
    }

    public Long getApplicationId() { return applicationId; }
    public Long getAuthorId() { return authorId; }
    public int getStars() { return stars; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
