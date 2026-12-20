package hr.algebra.costsplittingbackend.notification;

import hr.algebra.costsplittingbackend.group.GroupService;
import java.util.List;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Observer - ConcreteObserver #1 (obavijesti)           [Developer 4 - Obavijesti]
 *
 * Reagira na svaki ExpenseEvent: dohvati članove grupe, pretvori ih u primatelje i preda
 * {@link NotificationDispatcher}u koji ih šalje kroz uključene kanale (Abstract Factory).
 * Sam ne zna ni kako se poruka formatira ni kako se isporučuje.
 */
@Component
public class NotificationObserver implements ExpenseObserver {

    private final GroupService groups;
    private final NotificationDispatcher dispatcher;

    public NotificationObserver(GroupService groups, NotificationDispatcher dispatcher) {
        this.groups = groups;
        this.dispatcher = dispatcher;
    }

    @Override
    public void onEvent(ExpenseEvent event) {
        List<Recipient> recipients = groups.members(event.groupId()).stream()
                .map(m -> new Recipient(m.userId(), m.email(), m.fullName()))
                .toList();
        dispatcher.dispatch(event, recipients);
    }
}
