package kg.java.javaplatform.post;

import kg.java.javaplatform.media.SocialImage;
import kg.java.javaplatform.opportunity.OpportunityRepository;
import kg.java.javaplatform.opportunity.ParticipationService;
import kg.java.javaplatform.user.*;
import kg.java.javaplatform.web.SocialTheme;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class PostController {
    private final PostRepository posts;
    private final OpportunityRepository opportunities;
    private final UserRepository users;
    private final FavoriteRepository favorites;
    private final ParticipationService participation;

    public PostController(PostRepository posts, OpportunityRepository opportunities, UserRepository users,
                          FavoriteRepository favorites, ParticipationService participation) {
        this.posts = posts;
        this.opportunities = opportunities;
        this.users = users;
        this.favorites = favorites;
        this.participation = participation;
    }

    public record Entry(String email, LocalDateTime time, String title, String description,
                        String category, String city, Long id, Long opportunityId, String imagePath) {
        public Favorite.Kind kind() { return opportunityId == null ? Favorite.Kind.POST : Favorite.Kind.OPPORTUNITY; }
    }
    private record FavoriteKey(Favorite.Kind kind, Long itemId) {}
    public record Card(Long authorId, String authorName, String role, String roleLabel,
                       boolean avatar, Entry entry, boolean canApply, boolean favorite) {}

    @GetMapping("/feed")
    public String feed(@RequestParam(defaultValue = "") String kind,
                       @RequestParam(defaultValue = "") String category,
                       Authentication auth, Model model) {
        model.addAttribute("screen", "feed");
        model.addAttribute("kind", kind);
        model.addAttribute("cards", cards(current(auth), null, "opportunities".equals(kind), category, false));
        return "feed";
    }

    @GetMapping("/compose")
    public String compose(Authentication auth, Model model) {
        model.addAttribute("screen", "compose");
        model.addAttribute("organization", current(auth).getRole() == Role.ORGANIZATION);
        return "feed";
    }

    @PostMapping("/feed/create")
    public String create(@RequestParam(defaultValue = "") String content,
                         @RequestParam(required = false) MultipartFile photo,
                         Authentication auth, RedirectAttributes redirect) {
        String text = content.strip();
        try {
            if (text.length() > 2000 || (text.isEmpty() && (photo == null || photo.isEmpty()))) {
                throw new IllegalArgumentException("Добавь фото или текст до 2000 символов.");
            }
            var post = new Post(auth.getName(), text);
            post.setPhoto(SocialImage.read(photo, 1600));
            posts.save(post);
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/compose";
        }
        redirect.addFlashAttribute("success", "Публикация добавлена.");
        return "redirect:/feed";
    }

    @GetMapping({"/profile", "/profile/{id}"})
    public String profile(@PathVariable(required = false) Long id,
                          @RequestParam(defaultValue = "posts") String tab,
                          @RequestParam(defaultValue = "") String status, Authentication auth, Model model) {
        AppUser viewer = current(auth);
        AppUser profile = id == null ? viewer : users.findById(id).orElseThrow(PostController::missing);
        model.addAttribute("screen", "profile");
        model.addAttribute("profile", profile);
        boolean ownProfile = viewer.getId().equals(profile.getId());
        String section = switch (tab) {
            case "reviews" -> "reviews";
            case "favorites", "participation" -> ownProfile ? tab : "posts";
            default -> "posts";
        };
        model.addAttribute("ownProfile", ownProfile);
        model.addAttribute("profileTab", section);
        model.addAttribute("rating", participation.rating(profile.getId()));
        model.addAttribute("profileRole", SocialTheme.label(profile.getRole()));
        model.addAttribute("pageTheme", profile.getRole().name());
        switch (section) {
            case "reviews" -> model.addAttribute("reviews", participation.reviews(profile.getId()));
            case "participation" -> {
                String filter = Set.of("ACCEPTED", "COMPLETED").contains(status) ? status : "";
                model.addAttribute("applicationStatus", filter);
                model.addAttribute("applications", participation.applications(viewer).stream()
                        .filter(application -> filter.isEmpty() || filter.equals(application.status())).toList());
            }
            case "favorites" -> model.addAttribute("cards", cards(viewer, null, false, "", true));
            default -> model.addAttribute("cards", cards(viewer, profile, false, "", false));
        }
        return "feed";
    }

    @PostMapping("/profile")
    @Transactional
    public String updateProfile(@RequestParam String fullName, @RequestParam(defaultValue = "") String city,
                                @RequestParam(defaultValue = "") String specialization,
                                @RequestParam(defaultValue = "") String bio,
                                @RequestParam(required = false) MultipartFile avatar,
                                Authentication auth, RedirectAttributes redirect) {
        String name = fullName.strip();
        city = city.strip();
        specialization = specialization.strip();
        bio = bio.strip();
        try {
            if (name.length() < 2 || name.length() > 120 || city.length() > 100
                    || specialization.length() > 160 || bio.length() > 500) {
                throw new IllegalArgumentException("Проверь имя и длину полей профиля.");
            }
            SocialImage image = SocialImage.read(avatar, 512);
            AppUser user = current(auth);
            user.updateProfile(name, city, specialization, bio);
            if (image != null) user.setAvatar(image);
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/profile#edit-profile";
        }
        redirect.addFlashAttribute("success", "Профиль обновлён.");
        return "redirect:/profile";
    }

    @GetMapping("/media/posts/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> postImage(@PathVariable Long id) {
        return image(posts.findById(id).orElseThrow(PostController::missing).getPhoto());
    }

    @GetMapping("/media/opportunities/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> opportunityImage(@PathVariable Long id) {
        return image(opportunities.findById(id).orElseThrow(PostController::missing).getPhoto());
    }

    @GetMapping("/media/avatars/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> avatar(@PathVariable Long id) {
        return image(users.findById(id).orElseThrow(PostController::missing).getAvatar());
    }

    private List<Card> cards(AppUser viewer, AppUser profile, boolean onlyListings, String category, boolean savedOnly) {
        Set<FavoriteKey> saved = favorites.findByOwnerIdOrderByIdDesc(viewer.getId()).stream()
                .map(favorite -> new FavoriteKey(favorite.getKind(), favorite.getItemId()))
                .collect(Collectors.toSet());
        List<Entry> entries = new ArrayList<>();
        if (!onlyListings) {
            var published = savedOnly ? posts.findAllById(savedIds(saved, Favorite.Kind.POST))
                    : profile == null ? posts.findAllByOrderByCreatedAtDesc()
                    : posts.findByAuthorEmailOrderByCreatedAtDesc(profile.getEmail());
            for (var post : published) {
                entries.add(new Entry(post.getAuthorEmail(), post.getCreatedAt(), null, post.getContent(),
                        null, null, post.getId(), null, post.getPhoto() == null ? null : "/media/posts/" + post.getId()));
            }
        }
        var listings = savedOnly ? opportunities.findAllById(savedIds(saved, Favorite.Kind.OPPORTUNITY))
                : profile != null ? opportunities.findByOrganizationEmailOrderByCreatedAtDesc(profile.getEmail())
                : category.isBlank() ? opportunities.findAllByOrderByCreatedAtDesc()
                : opportunities.findByCategoryOrderByCreatedAtDesc(category);
        for (var listing : listings) {
            entries.add(new Entry(listing.getOrganizationEmail(), listing.getCreatedAt(), listing.getTitle(),
                    listing.getDescription(), categoryLabel(listing.getCategory()), listing.getCity(), listing.getId(),
                    listing.getId(), listing.getPhoto() == null ? null : "/media/opportunities/" + listing.getId()));
        }

        Set<String> emails = entries.stream().map(Entry::email).collect(Collectors.toSet());
        Map<String, AppUser> authors = emails.isEmpty() ? Map.of() : users.findByEmailIn(emails).stream()
                .collect(Collectors.toMap(AppUser::getEmail, Function.identity()));
        return entries.stream().sorted(Comparator.comparing(Entry::time).reversed()).map(entry -> {
            AppUser author = authors.get(entry.email());
            boolean favorite = saved.contains(new FavoriteKey(entry.kind(), entry.id()));
            boolean canApply = entry.opportunityId() != null && viewer.getRole() != Role.ORGANIZATION;
            if (author == null) return new Card(null, "Участник NIET", "NEUTRAL", "Участник", false, entry, canApply, favorite);
            return new Card(author.getId(), author.getFullName(), author.getRole().name(),
                    SocialTheme.label(author.getRole()), author.getAvatar() != null, entry, canApply, favorite);
        }).toList();
    }

    private static List<Long> savedIds(Set<FavoriteKey> saved, Favorite.Kind kind) {
        return saved.stream().filter(key -> key.kind() == kind).map(FavoriteKey::itemId).toList();
    }

    private static String categoryLabel(String category) {
        return switch (category) {
            case "VACANCY" -> "Вакансия";
            case "INTERNSHIP" -> "Стажировка";
            case "PRACTICE" -> "Практика";
            case "VOLUNTEERING" -> "Волонтёрство";
            case "SOCIAL_HELP" -> "Социальная помощь";
            default -> "Объявление";
        };
    }

    private AppUser current(Authentication auth) {
        return users.findByEmail(auth.getName()).orElseThrow(PostController::missing);
    }

    private static ResponseEntity<byte[]> image(SocialImage image) {
        if (image == null) throw missing();
        return image.response();
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
