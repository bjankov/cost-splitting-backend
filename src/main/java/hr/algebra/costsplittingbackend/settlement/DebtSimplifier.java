package hr.algebra.costsplittingbackend.settlement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;
import org.springframework.stereotype.Component;

/*
 * Podsustav za SettlementFacade (Developer 4): pretvara salda u MALI broj uplata.
 *
 * ALGORITAM (pohlepni, "greedy"): dok ima nepodmirenih, najveći dužnik plaća najvećem
 * vjerovniku iznos manji od njihova dva salda; ostatak se vraća u red. Svaka uplata
 * potpuno zatvara barem jednu osobu, pa za n osoba treba najviše n-1 uplata. Nije uvijek
 * apsolutni minimum (to je NP-težak problem), ali je u praksi vrlo blizu i lako ga je razumjeti.
 *
 * DETERMINIZAM: pri jednakim iznosima razlikuje se po UUID-u, da isti ulaz uvijek daje isti
 * izlaz (stabilan UI i testovi).
 * INVARIJANTA: zbroj salda mora biti 0; inače je u podacima greška i bacamo iznimku
 * umjesto da tiho prikažemo pogrešne uplate.
 */
@Component
public class DebtSimplifier {

    private static final class Entry {
        final UUID id;
        long amount;

        Entry(UUID id, long amount) {
            this.id = id;
            this.amount = amount;
        }
    }

    private static final Comparator<Entry> LARGEST_FIRST =
            Comparator.<Entry>comparingLong(e -> -e.amount).thenComparing(e -> e.id);

    public List<Transfer> simplify(Map<UUID, Long> net) {
        long total = net.values().stream().mapToLong(Long::longValue).sum();
        if (total != 0) {
            throw new IllegalStateException("Zbroj salda nije 0 (" + total + ").");
        }

        PriorityQueue<Entry> creditors = new PriorityQueue<>(LARGEST_FIRST);
        PriorityQueue<Entry> debtors = new PriorityQueue<>(LARGEST_FIRST);
        net.forEach((id, balance) -> {
            if (balance > 0) creditors.add(new Entry(id, balance));
            else if (balance < 0) debtors.add(new Entry(id, -balance));
        });

        List<Transfer> transfers = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Entry creditor = creditors.poll();
            Entry debtor = debtors.poll();
            long pay = Math.min(creditor.amount, debtor.amount);
            transfers.add(new Transfer(debtor.id, creditor.id, pay));
            creditor.amount -= pay;
            debtor.amount -= pay;
            if (creditor.amount > 0) creditors.add(creditor);
            if (debtor.amount > 0) debtors.add(debtor);
        }
        return transfers;
    }
}
