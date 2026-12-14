package kg.java.javaplatform.message;

import jakarta.persistence.*;
import kg.java.javaplatform.user.AppUser;
import org.hibernate.annotations.Nationalized;
import java.time.Instant;

/** One private message. Access is always scoped to the authenticated participant. */
@Entity
@Table(name = "kadam_messages", indexes = {
    @Index(name = "ix_message_sender_recipient", columnList = "sender_id,recipient_id,id"),
    @Index(name = "ix_message_recipient_read", columnList = "recipient_id,read_at")
})
public class ChatMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "sender_id", nullable = false)
    private AppUser sender;
    @ManyToOne(optional = false) @JoinColumn(name = "recipient_id", nullable = false)
    private AppUser recipient;
    @Nationalized @Column(nullable = false, length = 2000)
    private String body;
    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;
    @Column(name = "read_at")
    private Instant readAt;

    protected ChatMessage() {}
    public ChatMessage(AppUser sender, AppUser recipient, String body) {
        this.sender = sender; this.recipient = recipient; this.body = body;
        this.sentAt = Instant.now();
    }
    public Long getId() { return id; }
    public AppUser getSender() { return sender; }
    public AppUser getRecipient() { return recipient; }
    public String getBody() { return body; }
    public Instant getSentAt() { return sentAt; }
    public Instant getReadAt() { return readAt; }
}
