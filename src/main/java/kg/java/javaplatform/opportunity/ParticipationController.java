package kg.java.javaplatform.opportunity;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/participation")
class ParticipationController {
    private final ParticipationService service;

    ParticipationController(ParticipationService service) {
        this.service = service;
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam String action, Authentication auth,
                         RedirectAttributes redirect) {
        try {
            service.transition(id, action, auth.getName());
            redirect.addFlashAttribute("success", "Статус отклика обновлён.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/profile?tab=participation";
    }

    @PostMapping("/{id}/review")
    public String review(@PathVariable Long id, @RequestParam int stars,
                         @RequestParam(defaultValue = "") String comment, Authentication auth,
                         RedirectAttributes redirect) {
        try {
            service.review(id, auth.getName(), stars, comment);
            redirect.addFlashAttribute("success", "Оценка опубликована в профиле участника.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/profile?tab=participation";
    }
}
