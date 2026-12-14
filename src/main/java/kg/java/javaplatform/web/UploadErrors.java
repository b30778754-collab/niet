package kg.java.javaplatform.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class UploadErrors {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String oversized(HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "Фото должно весить до 8 МБ.");
        return switch (request.getServletPath()) {
            case "/profile" -> "redirect:/profile#edit-profile";
            case "/opportunities/create" -> "redirect:/compose#vacancy";
            default -> "redirect:/compose";
        };
    }
}
