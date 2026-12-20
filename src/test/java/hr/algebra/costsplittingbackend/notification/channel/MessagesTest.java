package hr.algebra.costsplittingbackend.notification.channel;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** UNIT test (Dev 4): Messages, zajednička rečenica o događaju koju koriste formatteri svih kanala. */
class MessagesTest {

    private static ExpenseEvent event(ExpenseEvent.Type type, long cents) {
        return new ExpenseEvent(type, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Ana", "Večera", cents);
    }

    @Test
    void describesEachEventTypeWithActorDescriptionAndAmount() {
        assertEquals("Ana je dodao/la trošak „Večera” (12,34 EUR).", Messages.describe(event(ExpenseEvent.Type.CREATED, 1234)));
        assertEquals("Ana je potvrdio/la trošak „Večera” (0,05 EUR).", Messages.describe(event(ExpenseEvent.Type.CONFIRMED, 5)));
        assertEquals("Ana je podmirio/la trošak „Večera” (100,00 EUR).", Messages.describe(event(ExpenseEvent.Type.SETTLED, 10000)));
    }
}
