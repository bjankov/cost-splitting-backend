package hr.algebra.costsplittingbackend.notification.channel;

import hr.algebra.costsplittingbackend.common.Money;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;

/*
 * Pomoćna klasa (Developer 4): rečenica o događaju koju dijele formatteri svih kanala.
 * Svaki kanal je okružuje po svom (email dodaje pozdrav i potpis), ali je sadržaj na jednom mjestu.
 */
final class Messages {

    private Messages() {}

    static String describe(ExpenseEvent e) {
        String what = switch (e.type()) {
            case CREATED -> "dodao/la trošak";
            case CONFIRMED -> "potvrdio/la trošak";
            case SETTLED -> "podmirio/la trošak";
        };
        return "%s je %s „%s” (%s).".formatted(e.actorName(), what, e.description(), Money.format(e.totalCents()));
    }
}
