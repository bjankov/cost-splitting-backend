package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.common.Prototype;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.split.SplitCalculator;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/*
 * ======================================================================================
 * Domenski objekt "Trošak" - mjesto gdje se susreću TRI obrasca
 * ======================================================================================
 *
 *  1. PROTOTYPE (Creational)  - {@link #copy()}: "ponovi trošak". Duboka kopija: stablo
 *     računa se kopira rekurzivno (BillCategory.copy), sudionici se kopiraju, a kopija
 *     UVIJEK kreće kao nova SKICA bez id-a i bez izračunatih udjela. Pozivatelj ne mora
 *     znati koja se polja smiju prenijeti, a koja ne; to zna sama klasa.
 *
 *  2. COMPOSITE (Structural)  - polje {@code bill}: korijen stabla (račun -> kategorija ->
 *     stavka). Ukupni iznos nije zasebno polje, nego {@code bill.totalCents()}, pa se
 *     ne može razići sa stavkama.
 *
 *  3. STATE (Behavioral)      - polje {@code state}: Expense je "Context"; confirm(),
 *     settle() i rename() delegiraju trenutnom stanju. Ovdje NEMA if (status == ...).
 *
 * Plus integracija s modulom podjele (Developer 2): {@link #toSplitRequest()} koristi
 * SplitRequest.builder() (obrazac Builder).
 *
 * ENKAPSULACIJA: transitionTo() i applyShares() su paket-privatni, pa ih mogu zvati samo
 * klase stanja iz istog paketa. Izvana se trošak može mijenjati samo kroz javne operacije
 * koje poštuju pravila stanja.
 */
public final class Expense implements Prototype<Expense> {

    private UUID id;
    private final UUID groupId;
    private final UUID payerId;
    private String description;
    private final SplitMode splitMode;
    private final BillCategory bill;
    private final List<ShareInput> inputs;
    private List<Share> shares;
    private ExpenseState state;
    private final Instant createdAt;

    private Expense(UUID id, UUID groupId, UUID payerId, String description, SplitMode splitMode,
                    BillCategory bill, List<ShareInput> inputs, List<Share> shares,
                    ExpenseState state, Instant createdAt) {
        this.id = id;
        this.groupId = groupId;
        this.payerId = payerId;
        this.description = description;
        this.splitMode = splitMode;
        this.bill = bill;
        this.inputs = List.copyOf(inputs);
        this.shares = List.copyOf(shares);
        this.state = state;
        this.createdAt = createdAt;
    }

    /** Novi trošak: uvijek počinje kao skica. */
    public static Expense draft(UUID groupId, UUID payerId, String description, SplitMode splitMode,
                                BillCategory bill, List<ShareInput> inputs) {
        if (description == null || description.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DESCRIPTION", "Opis troška je obavezan.");
        }
        if (bill.itemCount() == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_EXPENSE", "Trošak mora imati barem jednu stavku.");
        }
        return new Expense(null, groupId, payerId, description.trim(), splitMode, bill, inputs,
                List.of(), DraftState.INSTANCE, Instant.now());
    }

    /** Rekonstrukcija iz baze (koristi samo ExpenseRepository). */
    static Expense restore(UUID id, UUID groupId, UUID payerId, String description, SplitMode splitMode,
                           BillCategory bill, List<ShareInput> inputs, List<Share> shares,
                           ExpenseStatus status, Instant createdAt) {
        return new Expense(id, groupId, payerId, description, splitMode, bill, inputs, shares,
                ExpenseStates.of(status), createdAt);
    }

    // ---------------------------------------------------------------- State (operacije)

    /** Potvrda: izračuna podjelu i prelazi u CONFIRMED (pravila u stanju). */
    public void confirm(SplitCalculator calculator) {
        state.confirm(this, calculator);
    }

    public void settle() {
        state.settle(this);
    }

    public void rename(String newDescription) {
        state.ensureEditable();
        if (newDescription == null || newDescription.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DESCRIPTION", "Opis troška je obavezan.");
        }
        this.description = newDescription.trim();
    }

    void transitionTo(ExpenseState next) {
        this.state = next;
    }

    void applyShares(List<Share> calculated) {
        this.shares = List.copyOf(calculated);
    }

    // ---------------------------------------------------------------- Prototype

    /**
     * Duboka kopija kao NOVA SKICA: bez id-a, bez udjela, novi datum, opis s oznakom "(kopija)".
     * Original ostaje netaknut.
     */
    @Override
    public Expense copy() {
        return new Expense(null, groupId, payerId, description + " (kopija)", splitMode,
                bill.copy(), new ArrayList<>(inputs), List.of(), DraftState.INSTANCE, Instant.now());
    }

    // ---------------------------------------------------------------- Builder (integracija)

    /** Zahtjev za SplitEngine, složen Builderom. Iznos dolazi iz Composite stabla. */
    public SplitRequest toSplitRequest() {
        SplitRequest.Builder builder = SplitRequest.builder()
                .totalCents(totalCents())
                .mode(splitMode);
        inputs.forEach(in -> builder.participant(in.participantId(), in.value()));
        return builder.build();
    }

    // ---------------------------------------------------------------- pristup

    /** Composite: zbroj cijelog stabla, ne zasebno polje. */
    public long totalCents() { return bill.totalCents(); }

    public List<BillItem> items() {
        List<BillItem> out = new ArrayList<>();
        bill.collectItems(out);
        return out;
    }

    public UUID id() { return id; }
    public UUID groupId() { return groupId; }
    public UUID payerId() { return payerId; }
    public String description() { return description; }
    public SplitMode splitMode() { return splitMode; }
    public BillCategory bill() { return bill; }
    public List<ShareInput> inputs() { return inputs; }
    public List<Share> shares() { return shares; }
    public ExpenseStatus status() { return state.status(); }
    public Instant createdAt() { return createdAt; }

    /** Postavlja ga repozitorij nakon INSERT-a. */
    void assignId(UUID id) {
        this.id = id;
    }
}
