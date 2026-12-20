package hr.algebra.costsplittingbackend.notification;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.common.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/*
 * REST API in-app obavijesti (Developer 4).
 *  GET  /api/notifications           -> zadnjih 50 obavijesti prijavljenog korisnika
 *  POST /api/notifications/{id}/read -> 204; 404 ako obavijest ne postoji ili nije njegova
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public List<Notification> list(@AuthenticationPrincipal Jwt jwt) {
        return notifications.latest(CurrentUser.id(jwt));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        if (notifications.markRead(id, CurrentUser.id(jwt)) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "Obavijest nije pronađena.");
        }
    }
}
