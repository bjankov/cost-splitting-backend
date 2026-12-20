package hr.algebra.costsplittingbackend.notification;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/*
 * KLIJENT obrasca Abstract Factory                               [Developer 4 - Obavijesti]
 *
 * Radi isključivo s apstrakcijama (NotificationFactory, MessageFormatter, NotificationSender)
 * i ne zna ni jednu konkretnu klasu kanala. Za svaki UKLJUČENI kanal uzme njegovu tvornicu,
 * od nje dobije formatter i sender koji sigurno pripadaju zajedno, i pošalje poruku svakom
 * primatelju. Akter događaja ne dobiva obavijest o vlastitoj radnji.
 *
 * Uključeni kanali: svojstvo app.notifications.channels (zarezom odvojeno), zadano IN_APP.
 * Primjer u application.yaml:
 *   app.notifications.channels: IN_APP,EMAIL
 * Neispravan kanal u konfiguraciji = greška pri startu (brzo i glasno, ne tiho u produkciji).
 */
@Service
public class NotificationDispatcher {

    private final Map<ChannelType, NotificationFactory> factories;
    private final Set<ChannelType> enabled;

    public NotificationDispatcher(List<NotificationFactory> all,
                                  @Value("${app.notifications.channels:IN_APP}") Set<ChannelType> enabled) {
        Map<ChannelType, NotificationFactory> byChannel = new EnumMap<>(ChannelType.class);
        for (NotificationFactory f : all) {
            if (byChannel.put(f.channel(), f) != null) {
                throw new IllegalStateException("Više tvornica za kanal " + f.channel());
            }
        }
        this.factories = Collections.unmodifiableMap(byChannel);
        this.enabled = enabled;
    }

    public void dispatch(ExpenseEvent event, List<Recipient> recipients) {
        for (ChannelType channel : enabled) {
            NotificationFactory factory = factories.get(channel);
            if (factory == null) {
                continue;
            }
            MessageFormatter formatter = factory.createFormatter();
            NotificationSender sender = factory.createSender();
            for (Recipient recipient : recipients) {
                if (recipient.userId().equals(event.actorId())) {
                    continue;
                }
                sender.send(recipient, formatter.format(event, recipient));
            }
        }
    }
}
