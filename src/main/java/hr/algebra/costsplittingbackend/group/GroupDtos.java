package hr.algebra.costsplittingbackend.group;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/*
 * DTO-ovi grupa (Developer 3), skupljeni u jednu datoteku jer su sitni.
 * Zašto DTO, a ne izravno ExpenseGroup: oblik API-ja ne smije ovisiti o internom modelu.
 */
public final class GroupDtos {

    private GroupDtos() {}

    public record CreateGroupRequest(
            @NotBlank(message = "Naziv grupe je obavezan.")
            @Size(max = 100, message = "Naziv je predug.")
            String name) {}

    public record AddMemberRequest(
            @NotBlank(message = "Email je obavezan.")
            @Email(message = "Neispravan email.")
            String email) {}

    public record GroupSummary(UUID id, String name) {
        static GroupSummary from(ExpenseGroup g) {
            return new GroupSummary(g.id(), g.name());
        }
    }

    public record GroupDetails(UUID id, String name, UUID ownerId, List<GroupMember> members) {}
}
