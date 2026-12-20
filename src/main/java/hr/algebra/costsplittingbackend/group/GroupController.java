package hr.algebra.costsplittingbackend.group;

import hr.algebra.costsplittingbackend.common.CurrentUser;
import hr.algebra.costsplittingbackend.group.GroupDtos.AddMemberRequest;
import hr.algebra.costsplittingbackend.group.GroupDtos.CreateGroupRequest;
import hr.algebra.costsplittingbackend.group.GroupDtos.GroupDetails;
import hr.algebra.costsplittingbackend.group.GroupDtos.GroupSummary;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/*
 * REST API grupa (Developer 3). Sve rute traže JWT (SecurityConfig: anyRequest().authenticated()).
 *
 *  POST /api/groups                  {name}   -> 201 GroupSummary
 *  GET  /api/groups                           -> grupe prijavljenog korisnika
 *  GET  /api/groups/{id}                      -> detalji + članovi (samo članovi)
 *  POST /api/groups/{id}/members     {email}  -> 204 (samo vlasnik)
 */
@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groups;

    public GroupController(GroupService groups) {
        this.groups = groups;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupSummary create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateGroupRequest request) {
        return GroupSummary.from(groups.create(CurrentUser.id(jwt), request.name()));
    }

    @GetMapping
    public List<GroupSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return groups.listFor(CurrentUser.id(jwt)).stream().map(GroupSummary::from).toList();
    }

    @GetMapping("/{groupId}")
    public GroupDetails details(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId) {
        ExpenseGroup g = groups.get(CurrentUser.id(jwt), groupId);
        return new GroupDetails(g.id(), g.name(), g.ownerId(), groups.members(groupId));
    }

    @PostMapping("/{groupId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId,
                          @Valid @RequestBody AddMemberRequest request) {
        groups.addMember(CurrentUser.id(jwt), groupId, request.email());
    }
}
