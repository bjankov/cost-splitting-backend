package hr.algebra.costsplittingbackend.group;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/*
 * Pristup bazi za grupe (Developer 3).
 *
 * ZAŠTO JdbcClient, a ne CrudRepository kao kod User-a: ovdje nema agregata s lazy
 * učitavanjem ni dubokih grafova; upiti su mali i eksplicitni (join grupa-članovi-korisnici),
 * pa je SQL čitljiviji i lakše ga je obraniti nego mapiranje entiteta. JdbcClient dolazi s
 * već postojećim spring-boot-starter-data-jdbc, nova ovisnost nije potrebna.
 * ID-eve generiramo u aplikaciji (UUID.randomUUID()) da ne trebamo RETURNING.
 */
@Repository
public class GroupRepository {

    private final JdbcClient jdbc;

    public GroupRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Kreira grupu i odmah dodaje vlasnika kao člana. */
    public UUID create(String name, UUID ownerId) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO expense_groups (id, name, owner_id) VALUES (:id, :name, :owner)")
                .param("id", id).param("name", name).param("owner", ownerId).update();
        addMember(id, ownerId);
        return id;
    }

    public void addMember(UUID groupId, UUID userId) {
        jdbc.sql("INSERT INTO group_members (group_id, user_id) VALUES (:g, :u) ON CONFLICT DO NOTHING")
                .param("g", groupId).param("u", userId).update();
    }

    public boolean isMember(UUID groupId, UUID userId) {
        Long count = jdbc.sql("SELECT count(*) FROM group_members WHERE group_id = :g AND user_id = :u")
                .param("g", groupId).param("u", userId)
                .query(Long.class).single();
        return count != null && count > 0;
    }

    public Optional<ExpenseGroup> findById(UUID id) {
        return jdbc.sql("SELECT id, name, owner_id FROM expense_groups WHERE id = :id")
                .param("id", id)
                .query((rs, n) -> new ExpenseGroup(rs.getObject("id", UUID.class),
                        rs.getString("name"), rs.getObject("owner_id", UUID.class)))
                .optional();
    }

    public List<ExpenseGroup> findByMember(UUID userId) {
        return jdbc.sql("""
                        SELECT g.id, g.name, g.owner_id
                          FROM expense_groups g
                          JOIN group_members m ON m.group_id = g.id
                         WHERE m.user_id = :u
                         ORDER BY g.created_at DESC, g.id
                        """)
                .param("u", userId)
                .query((rs, n) -> new ExpenseGroup(rs.getObject("id", UUID.class),
                        rs.getString("name"), rs.getObject("owner_id", UUID.class)))
                .list();
    }

    public List<GroupMember> members(UUID groupId) {
        return jdbc.sql("""
                        SELECT u.id, u.full_name, u.email
                          FROM group_members m
                          JOIN users u ON u.id = m.user_id
                         WHERE m.group_id = :g
                         ORDER BY m.joined_at, u.id
                        """)
                .param("g", groupId)
                .query((rs, n) -> new GroupMember(rs.getObject("id", UUID.class),
                        rs.getString("full_name"), rs.getString("email")))
                .list();
    }
}
