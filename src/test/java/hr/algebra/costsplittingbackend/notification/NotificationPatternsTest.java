package hr.algebra.costsplittingbackend.notification;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Observer i Abstract Factory (Developer 4) bez Springa. */
class NotificationPatternsTest {

    private static final UUID GROUP = new UUID(1, 1);
    private static final UUID ANA = new UUID(0, 1);
    private static final UUID IVO = new UUID(0, 2);
    private static final ExpenseEvent EVENT =
            new ExpenseEvent(ExpenseEvent.Type.CONFIRMED, new UUID(9, 9), GROUP, ANA, "Ana", "Večera", 4500);

    // ------------------------------------------------------------------ Observer

    @Test
    void observer_allSubscribersReceiveEvent() {
        List<ExpenseEvent> a = new ArrayList<>();
        List<ExpenseEvent> b = new ArrayList<>();
        ExpenseEventPublisher publisher = new ExpenseEventPublisher(List.of(a::add, b::add));

        publisher.publish(EVENT);

        assertEquals(List.of(EVENT), a);
        assertEquals(List.of(EVENT), b);
    }

    @Test
    void observer_failingObserverDoesNotBreakOthersOrCaller() {
        List<ExpenseEvent> received = new ArrayList<>();
        ExpenseEventPublisher publisher = new ExpenseEventPublisher(
                List.of(e -> { throw new IllegalStateException("boom"); }, received::add));

        assertDoesNotThrowCompat(() -> publisher.publish(EVENT));
        assertEquals(1, received.size());
    }

    @Test
    void observer_unsubscribeStopsDelivery_andSubscribeIsIdempotent() {
        List<ExpenseEvent> received = new ArrayList<>();
        ExpenseObserver observer = received::add;
        ExpenseEventPublisher publisher = new ExpenseEventPublisher(List.of());

        publisher.subscribe(observer);
        publisher.subscribe(observer);
        publisher.publish(EVENT);
        assertEquals(1, received.size());

        publisher.unsubscribe(observer);
        publisher.publish(EVENT);
        assertEquals(1, received.size());
    }

    // ------------------------------------------------------------------ Abstract Factory

    /** Lažna obitelj proizvoda: formatter i sender zajedno pamte da pripadaju istom kanalu. */
    private static NotificationFactory fakeFactory(ChannelType type, List<String> sink) {
        return new NotificationFactory() {
            @Override public ChannelType channel() { return type; }
            @Override public MessageFormatter createFormatter() { return (e, r) -> type + ":" + e.description(); }
            @Override public NotificationSender createSender() { return (r, msg) -> sink.add(r.fullName() + "<-" + msg); }
        };
    }

    @Test
    void abstractFactory_dispatcherUsesMatchingFormatterAndSenderPerChannel_andSkipsActor() {
        List<String> inApp = new ArrayList<>();
        List<String> email = new ArrayList<>();
        NotificationDispatcher dispatcher = new NotificationDispatcher(
                List.of(fakeFactory(ChannelType.IN_APP, inApp), fakeFactory(ChannelType.EMAIL, email)),
                Set.of(ChannelType.IN_APP));

        dispatcher.dispatch(EVENT, List.of(new Recipient(ANA, null, "Ana"), new Recipient(IVO, "i@x.hr", "Ivo")));

        assertEquals(List.of("Ivo<-IN_APP:Večera"), inApp);   // Ana je akter -> preskočena
        assertTrue(email.isEmpty());                          // EMAIL nije uključen
    }

    @Test
    void abstractFactory_duplicateChannelFactoriesFailFast() {
        assertThrows(IllegalStateException.class, () -> new NotificationDispatcher(
                List.of(fakeFactory(ChannelType.IN_APP, new ArrayList<>()), fakeFactory(ChannelType.IN_APP, new ArrayList<>())),
                Set.of(ChannelType.IN_APP)));
    }

    private static void assertDoesNotThrowCompat(Runnable r) {
        r.run();
    }
}
