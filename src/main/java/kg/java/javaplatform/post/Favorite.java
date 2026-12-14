package kg.java.javaplatform.post;

import jakarta.persistence.*;

@Entity
@Table(name = "niet_favorites", uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "kind", "item_id"}))
public class Favorite {
    public enum Kind { POST, OPPORTUNITY }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "owner_id", nullable = false)
    private Long ownerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Kind kind;
    @Column(name = "item_id", nullable = false)
    private Long itemId;

    protected Favorite() {}
    Favorite(Long ownerId, Kind kind, Long itemId) {
        this.ownerId = ownerId;
        this.kind = kind;
        this.itemId = itemId;
    }

    public Kind getKind() { return kind; }
    public Long getItemId() { return itemId; }
}
