package kg.java.javaplatform.message;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import java.security.Principal;
import java.util.*;

@Controller
public class MessageController {
    private final MessageService service;
    public MessageController(MessageService service) { this.service = service; }
    public record SendRequest(String body) {}
    @GetMapping("/messages")
    public String page(Principal principal, Model model) {
        model.addAttribute("chatUser", MessageService.Person.from(service.current(principal.getName())));
        return "messages";
    }
    private <T> ResponseEntity<T> privateResponse(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
    @GetMapping("/api/messages/people") @ResponseBody
    public ResponseEntity<?> people(Principal p, @RequestParam(defaultValue="") String q, @RequestParam(defaultValue="0") int page) {
        return privateResponse(service.people(p.getName(), q.length() > 120 ? q.substring(0,120) : q, page));
    }
    @GetMapping("/api/messages/conversations") @ResponseBody
    public ResponseEntity<?> conversations(Principal p, @RequestParam(defaultValue="0") int page) {
        return privateResponse(service.conversations(p.getName(), page));
    }
    @GetMapping("/api/messages/unread") @ResponseBody
    public ResponseEntity<?> unread(Principal p) { return privateResponse(Map.of("count", service.unread(p.getName()))); }
    @GetMapping("/api/messages/with/{id}") @ResponseBody
    public ResponseEntity<?> history(Principal p, @PathVariable Long id,
            @RequestParam(required=false) Long before, @RequestParam(required=false) Long after) {
        return privateResponse(service.history(p.getName(), id, before, after));
    }
    @PostMapping("/api/messages/with/{id}") @ResponseBody
    public ResponseEntity<?> send(Principal p, @PathVariable Long id, @RequestBody SendRequest request) {
        return privateResponse(service.send(p.getName(), id, request.body()));
    }
    @PostMapping("/api/messages/with/{id}/read") @ResponseBody
    public ResponseEntity<?> read(Principal p, @PathVariable Long id, @RequestParam Long through) {
        service.markRead(p.getName(), id, through);
        return privateResponse(Map.of("ok", true));
    }
}
