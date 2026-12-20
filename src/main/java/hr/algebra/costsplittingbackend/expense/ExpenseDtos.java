package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.expense.bill.BillComponent;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/*
 * DTO-ovi troškova (Developer 3). Ulazni zahtjevi imaju Bean Validation; izlazni
 * {@link ExpenseResponse} je spljošten prikaz domenskog objekta za frontend.
 *
 * BillNode je REKURZIVNI record koji zrcali Composite stablo (obrazac Composite):
 * from() prolazi sučeljem BillComponent i ne razlikuje list od čvora, što je upravo poanta
 * obrasca. Frontend isto rekurzivno crta stablo.
 */
public final class ExpenseDtos {

    private ExpenseDtos() {}

    public record CreateExpenseRequest(
            @NotBlank(message = "Opis je obavezan.")
            @Size(max = 200, message = "Opis je predug.")
            String description,

            @NotNull(message = "Način podjele je obavezan.")
            SplitMode splitMode,

            @NotEmpty(message = "Trošak mora imati barem jednu stavku.")
            @Valid
            List<Item> items,

            /** Za EQUAL može biti prazno (= svi članovi grupe); za RATIO/EXACT je obavezno. */
            @Valid
            List<Participant> participants
    ) {
        public record Item(
                @NotBlank(message = "Naziv stavke je obavezan.")
                @Size(max = 100, message = "Naziv stavke je predug.")
                String name,

                @Size(max = 60, message = "Kategorija je preduga.")
                String category,

                @Min(value = 1, message = "Iznos stavke mora biti veći od nule.")
                long amountCents
        ) {}

        public record Participant(
                @NotNull(message = "ID sudionika je obavezan.") UUID userId,
                @Min(value = 0, message = "Vrijednost ne smije biti negativna.") long value
        ) {}
    }

    public record RenameRequest(
            @NotBlank(message = "Opis je obavezan.")
            @Size(max = 200, message = "Opis je predug.")
            String description) {}

    public record BillNode(String name, long totalCents, boolean leaf, List<BillNode> children) {
        static BillNode from(BillComponent component) {
            List<BillNode> kids = component.children().stream().map(BillNode::from).toList();
            return new BillNode(component.name(), component.totalCents(), kids.isEmpty(), kids);
        }
    }

    public record ExpenseResponse(
            UUID id, UUID groupId, UUID payerId, String description, SplitMode splitMode,
            ExpenseStatus status, long totalCents, BillNode bill, List<Share> shares) {

        static ExpenseResponse from(Expense e) {
            return new ExpenseResponse(e.id(), e.groupId(), e.payerId(), e.description(), e.splitMode(),
                    e.status(), e.totalCents(), BillNode.from(e.bill()), e.shares());
        }
    }
}
