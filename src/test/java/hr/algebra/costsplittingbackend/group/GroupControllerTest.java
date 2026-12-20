package hr.algebra.costsplittingbackend.group;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.group.GroupDtos.AddMemberRequest;
import hr.algebra.costsplittingbackend.group.GroupDtos.CreateGroupRequest;
import hr.algebra.costsplittingbackend.group.GroupDtos.GroupDetails;
import hr.algebra.costsplittingbackend.group.GroupDtos.GroupSummary;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

/** UNIT test (Dev 3): GroupController. GroupService je mock; provjerava se mapiranje na DTO i prosljeđivanje ID-a korisnika iz JWT-a. */
class GroupControllerTest {

    private final GroupService service = mock(GroupService.class);
    private final GroupController controller = new GroupController(service);
    private final UUID userId = UUID.randomUUID();
    private final UUID groupId = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(userId.toString()).build();

    @Test
    void create_returnsSummaryOfNewGroup() {
        when(service.create(userId, "Put")).thenReturn(new ExpenseGroup(groupId, "Put", userId));

        GroupSummary summary = controller.create(jwt, new CreateGroupRequest("Put"));

        assertEquals(new GroupSummary(groupId, "Put"), summary);
    }

    @Test
    void list_mapsGroupsToSummaries() {
        when(service.listFor(userId)).thenReturn(List.of(new ExpenseGroup(groupId, "Put", userId)));

        assertEquals(List.of(new GroupSummary(groupId, "Put")), controller.list(jwt));
    }

    @Test
    void details_includesMembers() {
        List<GroupMember> members = List.of(new GroupMember(userId, "Ana", "ana@example.com"));
        when(service.get(userId, groupId)).thenReturn(new ExpenseGroup(groupId, "Put", userId));
        when(service.members(groupId)).thenReturn(members);

        GroupDetails details = controller.details(jwt, groupId);

        assertEquals(new GroupDetails(groupId, "Put", userId, members), details);
    }

    @Test
    void addMember_delegatesWithRequesterAndEmail() {
        controller.addMember(jwt, groupId, new AddMemberRequest("ivo@example.com"));

        verify(service).addMember(userId, groupId, "ivo@example.com");
    }
}
