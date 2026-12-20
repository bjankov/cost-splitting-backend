package hr.algebra.costsplittingbackend.notification.channel;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.notification.ChannelType;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import hr.algebra.costsplittingbackend.notification.MessageFormatter;
import hr.algebra.costsplittingbackend.notification.NotificationRepository;
import hr.algebra.costsplittingbackend.notification.NotificationSender;
import hr.algebra.costsplittingbackend.notification.Recipient;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * UNIT test (Dev 4): obitelji proizvoda iz obrasca Abstract Factory (IN_APP i EMAIL).
 * NotificationRepository i JavaMailSender su mockovi, pa se provjerava samo što tvornice stvaraju
 * i kako njihovi proizvodi (formatter + sender) rade zajedno.
 */
class NotificationChannelsTest {

    private final UUID actor = UUID.randomUUID();
    private final Recipient ivo = new Recipient(UUID.randomUUID(), "ivo@example.com", "Ivo");

    private ExpenseEvent event(ExpenseEvent.Type type) {
        return new ExpenseEvent(type, UUID.randomUUID(), UUID.randomUUID(), actor, "Ana", "Večera", 4050);
    }

    // ------------------------------------------------------------------ IN_APP

    @Test
    void inApp_formatsEveryEventTypeAsShortSentenceWithAmount() {
        MessageFormatter formatter = new InAppNotificationFactory(mock(NotificationRepository.class)).createFormatter();

        assertEquals("Ana je dodao/la trošak „Večera” (40,50 EUR).", formatter.format(event(ExpenseEvent.Type.CREATED), ivo));
        assertEquals("Ana je potvrdio/la trošak „Večera” (40,50 EUR).", formatter.format(event(ExpenseEvent.Type.CONFIRMED), ivo));
        assertEquals("Ana je podmirio/la trošak „Večera” (40,50 EUR).", formatter.format(event(ExpenseEvent.Type.SETTLED), ivo));
    }

    @Test
    void inApp_senderStoresMessageForRecipient() {
        NotificationRepository repository = mock(NotificationRepository.class);
        InAppNotificationFactory factory = new InAppNotificationFactory(repository);

        factory.createSender().send(ivo, "Poruka");

        verify(repository).insert(ivo.userId(), "Poruka");
        assertEquals(ChannelType.IN_APP, factory.channel());
    }

    // ------------------------------------------------------------------ EMAIL

    @SuppressWarnings("unchecked")
    private ObjectProvider<JavaMailSender> providerOf(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        return provider;
    }

    @Test
    void email_formatterAddsGreetingAndSignature() {
        MessageFormatter formatter = new EmailNotificationFactory(providerOf(null), "from@x.hr").createFormatter();

        String text = formatter.format(event(ExpenseEvent.Type.CONFIRMED), ivo);

        assertTrue(text.startsWith("Poštovani/a Ivo,"));
        assertTrue(text.contains("Ana je potvrdio/la trošak „Večera” (40,50 EUR)."));
        assertTrue(text.endsWith("CostSplitting"));
    }

    @Test
    void email_senderSendsMessageThroughMailSender() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailNotificationFactory factory = new EmailNotificationFactory(providerOf(mailSender), "no-reply@x.hr");

        factory.createSender().send(ivo, "Tekst poruke");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertEquals("no-reply@x.hr", captor.getValue().getFrom());
        assertArrayEquals(new String[]{"ivo@example.com"}, captor.getValue().getTo());
        assertEquals("Tekst poruke", captor.getValue().getText());
        assertEquals("CostSplitting: nova obavijest", captor.getValue().getSubject());
        assertEquals(ChannelType.EMAIL, factory.channel());
    }

    @Test
    void email_withoutConfiguredMailServerIsSkippedQuietly() {
        NotificationSender sender = new EmailNotificationFactory(providerOf(null), "x@x.hr").createSender();

        sender.send(ivo, "Tekst"); // ne smije baciti iznimku niti srušiti aplikaciju
    }

    @Test
    void email_recipientWithoutEmailIsSkipped() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        NotificationSender sender = new EmailNotificationFactory(providerOf(mailSender), "x@x.hr").createSender();

        sender.send(new Recipient(UUID.randomUUID(), null, "Bez maila"), "Tekst");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
