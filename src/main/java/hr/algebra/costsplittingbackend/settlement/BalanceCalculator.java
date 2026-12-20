package hr.algebra.costsplittingbackend.settlement;

import hr.algebra.costsplittingbackend.expense.Expense;
import hr.algebra.costsplittingbackend.split.model.Share;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/*
 * Podsustav za SettlementFacade (Developer 4): računa NETO SALDO svakog člana.
 *
 *   saldo > 0  : grupa duguje toj osobi (platila je više nego što je njezin udio)
 *   saldo < 0  : osoba duguje grupi
 *   zbroj svih salda = 0 (invarijanta; svaki cent koji netko plati netko i duguje)
 *
 * Za svaki trošak: platitelj dobiva +ukupni iznos, svaki sudionik -svoj udio. Platitelj koji
 * je i sudionik prirodno dobije razliku. Uzimaju se samo POTVRĐENI troškovi (SKICA još nema
 * udjele, PODMIRENI su već riješeni); filtriranje radi pozivatelj.
 * Čista funkcija bez baze, pa se jednostavno unit testira.
 */
@Component
public class BalanceCalculator {

    public Map<UUID, Long> compute(Collection<UUID> memberIds, List<Expense> confirmedExpenses) {
        Map<UUID, Long> net = new LinkedHashMap<>();
        memberIds.forEach(id -> net.put(id, 0L));
        for (Expense expense : confirmedExpenses) {
            net.merge(expense.payerId(), expense.totalCents(), Long::sum);
            for (Share share : expense.shares()) {
                net.merge(share.participantId(), -share.amountCents(), Long::sum);
            }
        }
        return net;
    }
}
