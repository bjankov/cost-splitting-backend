package hr.algebra.costsplittingbackend.group;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** INTEGRACIJSKI test (Dev 3): GroupRepository nad pravim PostgreSQL-om (Testcontainers), bez mockova. */
class GroupRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired private GroupRepository groups;
    @Autowired private UserRepository users;

    private UUID user(String email, String name) {
        return users.save(User.withPassword(email, null, "HASH", name)).getId();
    }

    @Test
    void createAddsOwnerAsMember_andFindByIdReturnsGroup() {
        UUID ana = user("ana@example.com", "Ana");

        UUID id = groups.create("Put", ana);

        ExpenseGroup group = groups.findById(id).orElseThrow();
        assertEquals("Put", group.name());
        assertEquals(ana, group.ownerId());
        assertTrue(groups.isMember(id, ana));
    }

    @Test
    void findById_unknownGroupIsEmpty() {
        assertTrue(groups.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void addMember_isIdempotentAndMembershipIsPerGroup() {
        UUID ana = user("ana@example.com", "Ana");
        UUID ivo = user("ivo@example.com", "Ivo");
        UUID first = groups.create("Prva", ana);
        UUID second = groups.create("Druga", ana);

        groups.addMember(first, ivo);
        groups.addMember(first, ivo); // ON CONFLICT DO NOTHING

        assertTrue(groups.isMember(first, ivo));
        assertFalse(groups.isMember(second, ivo));
        assertEquals(2, groups.members(first).size());
    }

    @Test
    void findByMember_returnsOnlyGroupsOfThatUser() {
        UUID ana = user("ana@example.com", "Ana");
        UUID ivo = user("ivo@example.com", "Ivo");
        groups.create("Anina", ana);
        UUID shared = groups.create("Zajednička", ana);
        groups.addMember(shared, ivo);

        assertEquals(2, groups.findByMember(ana).size());
        List<ExpenseGroup> ivoGroups = groups.findByMember(ivo);
        assertEquals(1, ivoGroups.size());
        assertEquals("Zajednička", ivoGroups.get(0).name());
    }

    @Test
    void members_includeNameAndEmail() {
        UUID ana = user("ana@example.com", "Ana Anić");
        UUID id = groups.create("Put", ana);

        GroupMember member = groups.members(id).get(0);

        assertEquals(ana, member.userId());
        assertEquals("Ana Anić", member.fullName());
        assertEquals("ana@example.com", member.email());
    }
}
