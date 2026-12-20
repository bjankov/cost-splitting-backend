package hr.algebra.costsplittingbackend.group;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** UNIT test (Dev 3): GroupService. GroupRepository i UserRepository su mockovi; provjerava se autorizacija i pravila grupe. */
class GroupServiceTest {

    private final GroupRepository groups = mock(GroupRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final GroupService service = new GroupService(groups, users);
    private final UUID groupId = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final ExpenseGroup group = new ExpenseGroup(groupId, "Put", owner);

    private static void assertCode(ApiException e, HttpStatus status, String code) {
        assertEquals(status, e.getStatus());
        assertEquals(code, e.getCode());
    }

    @Test
    void create_trimsNameAndReturnsStoredGroup() {
        when(groups.create("Put", owner)).thenReturn(groupId);
        when(groups.findById(groupId)).thenReturn(Optional.of(group));

        assertSame(group, service.create(owner, "  Put "));
    }

    @Test
    void listFor_returnsGroupsOfUser() {
        when(groups.findByMember(owner)).thenReturn(List.of(group));

        assertEquals(List.of(group), service.listFor(owner));
    }

    @Test
    void get_returnsGroupForMember() {
        when(groups.isMember(groupId, owner)).thenReturn(true);
        when(groups.findById(groupId)).thenReturn(Optional.of(group));

        assertSame(group, service.get(owner, groupId));
    }

    @Test
    void get_nonMemberGets403() {
        when(groups.isMember(groupId, other)).thenReturn(false);

        assertCode(assertThrows(ApiException.class, () -> service.get(other, groupId)), HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
    }

    @Test
    void get_groupMissingLooksTheSameAsNotMember() {
        when(groups.isMember(groupId, owner)).thenReturn(true);
        when(groups.findById(groupId)).thenReturn(Optional.empty());

        assertCode(assertThrows(ApiException.class, () -> service.get(owner, groupId)), HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
    }

    @Test
    void members_delegatesToRepository() {
        List<GroupMember> members = List.of(new GroupMember(owner, "Ana", "ana@example.com"));
        when(groups.members(groupId)).thenReturn(members);

        assertSame(members, service.members(groupId));
    }

    @Test
    void addMember_ownerAddsUserFoundByNormalizedEmail() {
        UUID ivoId = UUID.randomUUID();
        User ivo = mock(User.class);
        when(ivo.getId()).thenReturn(ivoId);
        when(groups.isMember(groupId, owner)).thenReturn(true);
        when(groups.findById(groupId)).thenReturn(Optional.of(group));
        when(users.findByEmail("ivo@example.com")).thenReturn(Optional.of(ivo));

        service.addMember(owner, groupId, "  IVO@Example.com ");

        verify(groups).addMember(groupId, ivoId);
    }

    @Test
    void addMember_nonOwnerIsForbidden() {
        UUID memberId = UUID.randomUUID();
        when(groups.isMember(groupId, memberId)).thenReturn(true);
        when(groups.findById(groupId)).thenReturn(Optional.of(group));

        ApiException e = assertThrows(ApiException.class, () -> service.addMember(memberId, groupId, "x@y.hr"));

        assertCode(e, HttpStatus.FORBIDDEN, "NOT_GROUP_OWNER");
        verify(groups, never()).addMember(any(UUID.class), any(UUID.class));
    }

    @Test
    void addMember_outsiderCannotEvenSeeTheGroup() {
        when(groups.isMember(groupId, other)).thenReturn(false);

        assertCode(assertThrows(ApiException.class, () -> service.addMember(other, groupId, "x@y.hr")),
                HttpStatus.FORBIDDEN, "NOT_A_MEMBER");
    }

    @Test
    void addMember_unknownEmailIs404() {
        when(groups.isMember(groupId, owner)).thenReturn(true);
        when(groups.findById(groupId)).thenReturn(Optional.of(group));
        when(users.findByEmail("nitko@example.com")).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class, () -> service.addMember(owner, groupId, "nitko@example.com"));

        assertCode(e, HttpStatus.NOT_FOUND, "USER_NOT_FOUND");
    }

    @Test
    void requireMember_passesForMemberAndThrowsOtherwise() {
        when(groups.isMember(groupId, owner)).thenReturn(true);

        service.requireMember(groupId, owner);
        assertThrows(ApiException.class, () -> service.requireMember(groupId, other));
    }
}
