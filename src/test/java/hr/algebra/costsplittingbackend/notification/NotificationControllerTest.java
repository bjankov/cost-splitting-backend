package hr.algebra.costsplittingbackend.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.common.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

/** UNIT test (Dev 4): NotificationController. NotificationRepository je mock. */
class NotificationControllerTest {

    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final NotificationController controller = new NotificationController(repository);
    private final UUID userId = UUID.randomUUID();
    private final UUID notificationId = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(userId.toString()).build();

    @Test
    void list_returnsLatestNotificationsOfCurrentUser() {
        List<Notification> items = List.of(new Notification(notificationId, "Poruka", false, Instant.now()));
        when(repository.latest(userId)).thenReturn(items);

        assertSame(items, controller.list(jwt));
    }

    @Test
    void markRead_succeedsWhenOwnNotificationWasUpdated() {
        when(repository.markRead(notificationId, userId)).thenReturn(1);

        controller.markRead(jwt, notificationId);
    }

    @Test
    void markRead_unknownOrForeignNotificationIs404() {
        when(repository.markRead(notificationId, userId)).thenReturn(0);

        ApiException e = assertThrows(ApiException.class, () -> controller.markRead(jwt, notificationId));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertEquals("NOTIFICATION_NOT_FOUND", e.getCode());
    }
}
