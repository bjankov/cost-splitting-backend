package hr.algebra.costsplittingbackend.notification.channel;

import hr.algebra.costsplittingbackend.notification.ChannelType;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import hr.algebra.costsplittingbackend.notification.MessageFormatter;
import hr.algebra.costsplittingbackend.notification.NotificationFactory;
import hr.algebra.costsplittingbackend.notification.NotificationSender;
import hr.algebra.costsplittingbackend.notification.Recipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Abstract Factory - ConcreteFactory "EMAIL"            [Developer 4 - Obavijesti]
 *
 * Proizvodi obitelj za email: formalan tekst s pozdravom (formatter) i slanje preko Spring
 * JavaMailSendera (sender). Vidi {@link NotificationFactory}.
 *
 * Zašto ObjectProvider<JavaMailSender>: Spring Boot napravi JavaMailSender bean TEK kad je
 * postavljen spring.mail.host. Da je ovdje izravna ovisnost, cijela aplikacija ne bi
 * startala bez mail konfiguracije. ObjectProvider.getIfAvailable() vraća null ako bean ne
 * postoji, pa sender tada samo zabilježi da email nije konfiguriran. Kanal je zadano
 * ISKLJUČEN (vidi NotificationDispatcher).
 */
@Component
public class EmailNotificationFactory implements NotificationFactory {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;

    public EmailNotificationFactory(ObjectProvider<JavaMailSender> mailSender,
                                    @Value("${app.notifications.mail-from:no-reply@costsplitting.local}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override public ChannelType channel() { return ChannelType.EMAIL; }

    @Override
    public MessageFormatter createFormatter() {
        return new EmailFormatter();
    }

    @Override
    public NotificationSender createSender() {
        return new EmailSender(mailSender, from);
    }

    /** ConcreteProduct: formalan tekst s pozdravom i potpisom. */
    static final class EmailFormatter implements MessageFormatter {
        @Override
        public String format(ExpenseEvent event, Recipient recipient) {
            return "Poštovani/a %s,%n%n%s%n%nCostSplitting".formatted(recipient.fullName(), Messages.describe(event));
        }
    }

    /** ConcreteProduct: isporuka putem SMTP-a. */
    static final class EmailSender implements NotificationSender {
        private static final Logger log = LoggerFactory.getLogger(EmailSender.class);

        private final ObjectProvider<JavaMailSender> mailSender;
        private final String from;

        EmailSender(ObjectProvider<JavaMailSender> mailSender, String from) {
            this.mailSender = mailSender;
            this.from = from;
        }

        @Override
        public void send(Recipient recipient, String message) {
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) {
                log.warn("Email kanal je uključen, ali spring.mail.host nije postavljen. Preskačem.");
                return;
            }
            if (recipient.email() == null) {
                return; // korisnik nema email (registriran telefonom)
            }
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(recipient.email());
            mail.setSubject("CostSplitting: nova obavijest");
            mail.setText(message);
            sender.send(mail);
        }
    }
}
