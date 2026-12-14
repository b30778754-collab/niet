package kg.java.javaplatform.message;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;

public interface MessageRepository extends JpaRepository<ChatMessage, Long> {
    String PAIR = "((m.sender.id=:me and m.recipient.id=:peer) or (m.sender.id=:peer and m.recipient.id=:me))";

    @Query("select m from ChatMessage m where " + PAIR + " and m.id < :before order by m.id desc")
    List<ChatMessage> history(@Param("me") Long me, @Param("peer") Long peer,
                             @Param("before") Long before, Pageable page);
    @Query("select m from ChatMessage m where " + PAIR + " and m.id > :after order by m.id asc")
    List<ChatMessage> updates(@Param("me") Long me, @Param("peer") Long peer,
                             @Param("after") Long after, Pageable page);
    @Query("select m from ChatMessage m where (m.sender.id=:me or m.recipient.id=:me) " +
        "and not exists (select n.id from ChatMessage n where n.id > m.id and " +
        "((n.sender.id=m.sender.id and n.recipient.id=m.recipient.id) or " +
        "(n.sender.id=m.recipient.id and n.recipient.id=m.sender.id))) order by m.id desc")
    List<ChatMessage> conversations(@Param("me") Long me, Pageable page);
    long countByRecipientIdAndReadAtIsNull(Long recipientId);
    long countByRecipientIdAndSenderIdAndReadAtIsNull(Long recipientId, Long senderId);
    @Query("select max(m.id) from ChatMessage m where m.sender.id=:me and m.recipient.id=:peer and m.readAt is not null")
    Long readThrough(@Param("me") Long me, @Param("peer") Long peer);
    @Modifying
    @Query("update ChatMessage m set m.readAt=:now where m.recipient.id=:me and m.sender.id=:peer " +
        "and m.readAt is null and m.id<=:through")
    int markRead(@Param("me") Long me, @Param("peer") Long peer,
                 @Param("through") Long through, @Param("now") Instant now);
}
