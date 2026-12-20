package hr.algebra.costsplittingbackend.group;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.common.IdentifierNormalizer;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/*
 * Poslovna logika grupa (Developer 3).
 *
 * Ovo je i "sigurnosna vrata" za ostale module: requireMember() koriste ExpenseService,
 * SettlementFacade i NotificationObserver. Svaki pristup grupi ide kroz provjeru članstva,
 * pa korisnik nikad ne vidi tuđe grupe/troškove. Za nepostojeću grupu i za grupu čiji
 * korisnik nije član vraćamo ISTI odgovor (403), da se ne otkriva postoji li grupa.
 */
@Service
public class GroupService {

    private final GroupRepository groups;
    private final UserRepository users;

    public GroupService(GroupRepository groups, UserRepository users) {
        this.groups = groups;
        this.users = users;
    }

    @Transactional
    public ExpenseGroup create(UUID ownerId, String name) {
        UUID id = groups.create(name.trim(), ownerId);
        return groups.findById(id).orElseThrow();
    }

    public List<ExpenseGroup> listFor(UUID userId) {
        return groups.findByMember(userId);
    }

    public ExpenseGroup get(UUID userId, UUID groupId) {
        requireMember(groupId, userId);
        return groups.findById(groupId).orElseThrow(GroupService::notMember);
    }

    public List<GroupMember> members(UUID groupId) {
        return groups.members(groupId);
    }

    /** Samo vlasnik grupe dodaje članove; korisnik se traži po emailu i mora već imati račun. */
    @Transactional
    public void addMember(UUID requesterId, UUID groupId, String email) {
        ExpenseGroup group = get(requesterId, groupId);
        if (!group.ownerId().equals(requesterId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_GROUP_OWNER", "Samo vlasnik grupe dodaje članove.");
        }
        String normalized = IdentifierNormalizer.email(email);
        User user = users.findByEmail(normalized).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Korisnik s tim emailom nije registriran."));
        groups.addMember(groupId, user.getId());
    }

    public void requireMember(UUID groupId, UUID userId) {
        if (!groups.isMember(groupId, userId)) {
            throw notMember();
        }
    }

    private static ApiException notMember() {
        return new ApiException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER", "Niste član ove grupe.");
    }
}
