package kg.java.javaplatform.post;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findByOwnerIdOrderByIdDesc(Long ownerId);
    boolean existsByOwnerIdAndKindAndItemId(Long ownerId, Favorite.Kind kind, Long itemId);
    void deleteByOwnerIdAndKindAndItemId(Long ownerId, Favorite.Kind kind, Long itemId);
}
