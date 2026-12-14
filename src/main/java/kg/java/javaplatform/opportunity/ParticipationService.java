package kg.java.javaplatform.opportunity;

import kg.java.javaplatform.user.*;
import kg.java.javaplatform.web.SocialTheme;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ParticipationService {
    private final OpportunityApplicationRepository applications;
    private final ParticipationReviewRepository reviews;
    private final UserRepository users;

    ParticipationService(OpportunityApplicationRepository applications, ParticipationReviewRepository reviews,
                         UserRepository users) {
        this.applications = applications;
        this.reviews = reviews;
        this.users = users;
    }

    public record Rating(double average, int count) {}
    public record Review(Long authorId, String author, int stars, String comment, LocalDateTime time) {}
    public record Application(Long id, String title, Long peerId, String peer, String peerRole,
                              String status, String statusLabel, boolean canReview) {}

    @Transactional(readOnly = true)
    public Rating rating(Long profileId) {
        List<ParticipationReview> received = reviews.findByRecipientIdOrderByCreatedAtDescIdDesc(profileId);
        return new Rating(received.stream().mapToInt(ParticipationReview::getStars).average().orElse(0), received.size());
    }

    @Transactional(readOnly = true)
    public List<Review> reviews(Long profileId) {
        var received = reviews.findByRecipientIdOrderByCreatedAtDescIdDesc(profileId);
        var authors = users.findAllById(received.stream().map(ParticipationReview::getAuthorId)
                        .collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(AppUser::getId, AppUser::getFullName));
        return received.stream().map(review -> new Review(review.getAuthorId(),
                authors.getOrDefault(review.getAuthorId(), "Участник NIET"),
                review.getStars(), review.getComment(), review.getCreatedAt())).toList();
    }

    @Transactional(readOnly = true)
    public List<Application> applications(AppUser viewer) {
        boolean company = viewer.getRole() == Role.ORGANIZATION;
        var rows = company ? applications.findForOrganization(viewer.getEmail())
                : applications.findForApplicant(viewer.getEmail());
        var sentReviews = reviews.findByAuthorId(viewer.getId()).stream()
                .map(ParticipationReview::getApplicationId).collect(Collectors.toSet());
        var emails = rows.stream().map(row -> peerEmail(row, company)).collect(Collectors.toSet());
        var peers = emails.isEmpty() ? Map.<String, AppUser>of()
                : users.findByEmailIn(emails).stream().collect(Collectors.toMap(AppUser::getEmail, Function.identity()));
        return rows.stream().map(row -> {
            AppUser peer = peers.get(peerEmail(row, company));
            return new Application(row.getId(), row.getOpportunity().getTitle(),
                    peer == null ? null : peer.getId(), peer == null ? "Участник NIET" : peer.getFullName(),
                    peer == null ? "" : SocialTheme.label(peer.getRole()), row.getStatus(), statusLabel(row.getStatus()),
                    peer != null && "COMPLETED".equals(row.getStatus()) && !sentReviews.contains(row.getId()));
        }).toList();
    }

    @Transactional
    public void transition(Long id, String action, String email) {
        var row = findLocked(id);
        var company = users.findByEmail(email).orElseThrow();
        if (company.getRole() != Role.ORGANIZATION || !row.getOpportunity().getOrganizationEmail().equals(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!row.transition(action)) {
            throw new IllegalArgumentException("Этот отклик уже изменился. Проверь его текущий статус.");
        }
    }

    @Transactional
    public void review(Long id, String email, int stars, String comment) {
        var row = findLocked(id);
        boolean company = row.getOpportunity().getOrganizationEmail().equals(email);
        if (!company && !row.getApplicantEmail().equals(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!"COMPLETED".equals(row.getStatus())) {
            throw new IllegalArgumentException("Отзыв можно оставить после завершения участия.");
        }

        String text = comment.strip();
        if (stars < 1 || stars > 5 || text.length() > 1000) {
            throw new IllegalArgumentException("Выбери оценку от 1 до 5. Отзыв должен быть до 1000 символов.");
        }

        var author = users.findByEmail(email).orElseThrow();
        var peer = users.findByEmail(peerEmail(row, company))
                .orElseThrow(() -> new IllegalArgumentException("Профиль участника больше недоступен."));
        if (author.getId().equals(peer.getId()) || reviews.existsByApplicationIdAndAuthorId(id, author.getId())) {
            throw new IllegalArgumentException("По этому участию уже оставлена оценка.");
        }
        reviews.save(new ParticipationReview(id, author.getId(), peer.getId(), stars, text));
    }

    private OpportunityApplication findLocked(Long id) {
        return applications.findLocked(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static String peerEmail(OpportunityApplication row, boolean company) {
        return company ? row.getApplicantEmail() : row.getOpportunity().getOrganizationEmail();
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "ACCEPTED" -> "Принят";
            case "REJECTED" -> "Отклонён";
            case "COMPLETED" -> "Участие завершено";
            default -> "На рассмотрении";
        };
    }
}
