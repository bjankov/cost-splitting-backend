package hr.algebra.costsplittingbackend.notification;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/*
 * Pristup tablici notifications (Developer 4). Koristi ga in-app kanal (insert) i controller
 * (čitanje i oznaka pročitano). Pri oznaci pročitanim uvjet "AND user_id = :u" sprječava da
 * korisnik mijenja tuđe obavijesti poznavanjem ID-a.
 */
@Repository
public class NotificationRepository {

    private static final int LIMIT = 50;

    private final JdbcClient jdbc;

    public NotificationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID userId, String message) {
        jdbc.sql("INSERT INTO notifications (id, user_id, message) VALUES (:id, :u, :m)")
                .param("id", UUID.randomUUID()).param("u", userId).param("m", message).update();
    }

    public List<Notification> latest(UUID userId) {
        return jdbc.sql("""
                        SELECT id, message, is_read, created_at FROM notifications
                         WHERE user_id = :u ORDER BY created_at DESC, id LIMIT :limit""")
                .param("u", userId).param("limit", LIMIT)
                .query((rs, n) -> new Notification(rs.getObject("id", UUID.class), rs.getString("message"),
                        rs.getBoolean("is_read"), rs.getObject("created_at", OffsetDateTime.class).toInstant()))
                .list();
    }

    public int markRead(UUID id, UUID userId) {
        return jdbc.sql("UPDATE notifications SET is_read = true WHERE id = :id AND user_id = :u")
                .param("id", id).param("u", userId).update();
    }
}
