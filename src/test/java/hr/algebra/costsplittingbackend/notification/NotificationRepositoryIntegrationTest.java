package hr.algebra.costsplittingbackend.notification;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** INTEGRACIJSKI test (Dev 4): NotificationRepository nad pravim PostgreSQL-om, bez mockova. */
class NotificationRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired private NotificationRepository notifications;
    @Autowired private UserRepository users;

    private UUID user(String email) {
        return users.save(User.withPassword(email, null, "H", "Korisnik")).getId();
    }

    @Test
    void insertAndLatest_returnOnlyOwnNotificationsNewestFirstAsUnread() {
        UUID ana = user("ana@example.com");
        UUID ivo = user("ivo@example.com");
        notifications.insert(ana, "Prva");
        notifications.insert(ana, "Druga");
        notifications.insert(ivo, "Tuđa");

        List<Notification> latest = notifications.latest(ana);

        assertEquals(2, latest.size());
        assertEquals("Druga", latest.get(0).message());
        assertFalse(latest.get(0).read());
        assertNotNull(latest.get(0).createdAt());
        assertEquals(1, notifications.latest(ivo).size());
    }

    @Test
    void latest_isLimitedToFiftyNotifications() {
        UUID ana = user("ana@example.com");
        for (int i = 0; i < 55; i++) {
            notifications.insert(ana, "Poruka " + i);
        }

        assertEquals(50, notifications.latest(ana).size());
    }

    @Test
    void markRead_updatesOnlyOwnNotification() {
        UUID ana = user("ana@example.com");
        UUID ivo = user("ivo@example.com");
        notifications.insert(ana, "Poruka");
        UUID id = notifications.latest(ana).get(0).id();

        assertEquals(0, notifications.markRead(id, ivo));          // tuđu obavijest nije moguće mijenjati
        assertFalse(notifications.latest(ana).get(0).read());
        assertEquals(1, notifications.markRead(id, ana));
        assertTrue(notifications.latest(ana).get(0).read());
        assertEquals(0, notifications.markRead(UUID.randomUUID(), ana));
    }
}
