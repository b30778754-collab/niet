package kg.java.javaplatform.opportunity;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OpportunityRepository
        extends JpaRepository<Opportunity, Long> {

    List<Opportunity> findAllByOrderByCreatedAtDesc();

    List<Opportunity> findByCategoryOrderByCreatedAtDesc(
            String category
    );

    List<Opportunity> findByOrganizationEmailOrderByCreatedAtDesc(String email);
}
