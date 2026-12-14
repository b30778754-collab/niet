package kg.java.javaplatform.opportunity;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

public interface OpportunityApplicationRepository
        extends JpaRepository<OpportunityApplication, Long> {

    boolean existsByOpportunityIdAndApplicantEmail(
            Long opportunityId,
            String applicantEmail
    );

    @Query("select a from OpportunityApplication a join fetch a.opportunity o where a.applicantEmail = :email order by a.createdAt desc, a.id desc")
    List<OpportunityApplication> findForApplicant(String email);

    @Query("select a from OpportunityApplication a join fetch a.opportunity o where o.organizationEmail = :email order by a.createdAt desc, a.id desc")
    List<OpportunityApplication> findForOrganization(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from OpportunityApplication a where a.id = :id")
    Optional<OpportunityApplication> findLocked(Long id);
}
