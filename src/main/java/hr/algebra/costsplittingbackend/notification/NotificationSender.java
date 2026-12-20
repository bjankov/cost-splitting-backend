package hr.algebra.costsplittingbackend.notification;

/*
 * OBRAZAC: Abstract Factory - AbstractProduct #2 (isporuka)     [Developer 4 - Obavijesti]
 * Isporučuje već formatiranu poruku primatelju kroz određeni kanal. Vidi {@link NotificationFactory}.
 */
public interface NotificationSender {

    void send(Recipient recipient, String message);
}
