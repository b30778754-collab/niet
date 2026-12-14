package kg.java.javaplatform.post;

import kg.java.javaplatform.opportunity.OpportunityRepository;
import kg.java.javaplatform.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/favorites")
class FavoriteController {
    private final FavoriteRepository favorites;
    private final PostRepository posts;
    private final OpportunityRepository opportunities;
    private final UserRepository users;

    FavoriteController(FavoriteRepository favorites, PostRepository posts,
                       OpportunityRepository opportunities, UserRepository users) {
        this.favorites = favorites;
        this.posts = posts;
        this.opportunities = opportunities;
        this.users = users;
    }

    @PostMapping("/{kind}/{id}")
    @Transactional
    public String save(@PathVariable Favorite.Kind kind, @PathVariable Long id, @RequestParam boolean saved,
                       @RequestParam(defaultValue = "feed") String from, @RequestParam(required = false) Long profileId,
                       Authentication auth) {
        Long owner = users.lockByEmail(auth.getName()).orElseThrow().getId();
        if (saved) {
            boolean exists = kind == Favorite.Kind.POST ? posts.existsById(id) : opportunities.existsById(id);
            if (!exists) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if (!favorites.existsByOwnerIdAndKindAndItemId(owner, kind, id)) {
                favorites.save(new Favorite(owner, kind, id));
            }
        } else {
            favorites.deleteByOwnerIdAndKindAndItemId(owner, kind, id);
        }

        return switch (from) {
            case "favorites" -> "redirect:/profile?tab=favorites";
            case "profile" -> profileId == null ? "redirect:/profile" : "redirect:/profile/" + profileId;
            case "opportunities" -> "redirect:/feed?kind=opportunities";
            default -> "redirect:/feed";
        };
    }
}
