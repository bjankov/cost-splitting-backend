package hr.algebra.costsplittingbackend.settlement;

import java.util.List;
import java.util.UUID;

/*
 * Odgovor fasade (Developer 4): sve što frontend treba za ekran "Salda" u jednom objektu.
 * Imena su ugrađena da frontend ne mora posebno dohvaćati članove.
 */
public record SettlementReport(List<MemberBalance> balances, List<TransferView> transfers,
                               long confirmedTotalCents) {

    public record MemberBalance(UUID userId, String fullName, long netCents) {}

    public record TransferView(UUID fromUserId, String fromName, UUID toUserId, String toName, long amountCents) {}
}
