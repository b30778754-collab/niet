package kg.java.javaplatform.message;

import kg.java.javaplatform.user.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class MessageService {
    public record Person(Long id, String name, String role, String city) {
        static Person from(AppUser u) { return new Person(u.getId(), u.getFullName(), u.getRole().name(), u.getCity()); }
    }
    public record Message(Long id, Long senderId, String body, Instant sentAt, Instant readAt) {
        static Message from(ChatMessage m) { return new Message(m.getId(), m.getSender().getId(), m.getBody(), m.getSentAt(), m.getReadAt()); }
    }
    public record Conversation(Person person, Message lastMessage, long unread) {}
    public record History(Person person, List<Message> messages, Long readThrough) {}
    private final UserRepository users;
    private final MessageRepository messages;
    public MessageService(UserRepository users, MessageRepository messages) { this.users = users; this.messages = messages; }
    public AppUser current(String email) {
        return users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
    private AppUser peer(Long me, Long id) {
        if (Objects.equals(me, id)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Выберите другого пользователя");
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
    }
    public List<Person> people(String email, String search, int page) {
        return users.findByIdNotAndFullNameContainingIgnoreCaseOrderByFullNameAscIdAsc(
            current(email).getId(), search.strip(), PageRequest.of(Math.max(0, page), 30))
            .stream().map(Person::from).toList();
    }
    public List<Conversation> conversations(String email, int page) {
        Long me = current(email).getId();
        return messages.conversations(me, PageRequest.of(Math.max(0, page), 30)).stream().map(m -> {
            AppUser other = m.getSender().getId().equals(me) ? m.getRecipient() : m.getSender();
            return new Conversation(Person.from(other), Message.from(m),
                messages.countByRecipientIdAndSenderIdAndReadAtIsNull(me, other.getId()));
        }).toList();
    }
    public long unread(String email) { return messages.countByRecipientIdAndReadAtIsNull(current(email).getId()); }
    public History history(String email, Long peerId, Long before, Long after) {
        Long me = current(email).getId();
        AppUser other = peer(me, peerId);
        List<ChatMessage> found;
        if (after != null) found = messages.updates(me, peerId, after, PageRequest.of(0, 50));
        else {
            found = new ArrayList<>(messages.history(me, peerId, before == null ? Long.MAX_VALUE : before, PageRequest.of(0, 50)));
            Collections.reverse(found);
        }
        return new History(Person.from(other), found.stream().map(Message::from).toList(), messages.readThrough(me, peerId));
    }
    @Transactional
    public Message send(String email, Long peerId, String text) {
        if (text == null || text.isBlank() || text.length() > 2000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Сообщение должно содержать от 1 до 2000 символов");
        AppUser me = current(email);
        return Message.from(messages.save(new ChatMessage(me, peer(me.getId(), peerId), text.strip())));
    }
    @Transactional
    public void markRead(String email, Long peerId, Long through) {
        Long me = current(email).getId();
        peer(me, peerId);
        messages.markRead(me, peerId, through, Instant.now());
    }
}
