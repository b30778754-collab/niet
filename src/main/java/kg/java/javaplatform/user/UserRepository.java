package kg.java.javaplatform.user;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UserRepository extends JpaRepository<AppUser,Long> {
    Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);
    List<AppUser> findByIdNotAndFullNameContainingIgnoreCaseOrderByFullNameAscIdAsc(Long id, String name, Pageable page);

    List<AppUser> findByEmailIn(java.util.Collection<String> emails);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from AppUser u where u.email = :email")
    Optional<AppUser> lockByEmail(String email);
}
