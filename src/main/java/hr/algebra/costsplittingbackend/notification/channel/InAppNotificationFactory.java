package hr.algebra.costsplittingbackend.notification.channel;

import hr.algebra.costsplittingbackend.notification.ChannelType;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import hr.algebra.costsplittingbackend.notification.MessageFormatter;
import hr.algebra.costsplittingbackend.notification.NotificationFactory;
import hr.algebra.costsplittingbackend.notification.NotificationRepository;
import hr.algebra.costsplittingbackend.notification.NotificationSender;
import hr.algebra.costsplittingbackend.notification.Recipient;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Abstract Factory - ConcreteFactory "IN_APP"           [Developer 4 - Obavijesti]
 *
 * Proizvodi obitelj za kanal u aplikaciji: kratka rečenica (formatter) koja se sprema u
 * tablicu notifications (sender), a frontend je prikazuje. Vidi {@link NotificationFactory}.
 */
@Component
public class InAppNotificationFactory implements NotificationFactory {

    private final NotificationRepository repository;

    public InAppNotificationFactory(NotificationRepository repository) {
        this.repository = repository;
    }

    @Override public ChannelType channel() { return ChannelType.IN_APP; }

    @Override
    public MessageFormatter createFormatter() {
        return new InAppFormatter();
    }

    @Override
    public NotificationSender createSender() {
        return new InAppSender(repository);
    }

    /** ConcreteProduct: kratka poruka. */
    static final class InAppFormatter implements MessageFormatter {
        @Override
        public String format(ExpenseEvent event, Recipient recipient) {
            return Messages.describe(event);
        }
    }

    /** ConcreteProduct: isporuka = spremanje u bazu. */
    static final class InAppSender implements NotificationSender {
        private final NotificationRepository repository;

        InAppSender(NotificationRepository repository) {
            this.repository = repository;
        }

        @Override
        public void send(Recipient recipient, String message) {
            repository.insert(recipient.userId(), message);
        }
    }
}
