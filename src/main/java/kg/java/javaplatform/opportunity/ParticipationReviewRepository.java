package kg.java.javaplatform.opportunity;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

interface ParticipationReviewRepository extends JpaRepository<ParticipationReview, Long> {
    List<ParticipationReview> findByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientId);
    List<ParticipationReview> findByAuthorId(Long authorId);
    boolean existsByApplicationIdAndAuthorId(Long applicationId, Long authorId);
}
