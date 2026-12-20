package hr.algebra.costsplittingbackend.notification;

/*
 * OBRAZAC: Abstract Factory - AbstractProduct #1 (formatiranje) [Developer 4 - Obavijesti]
 * Pretvara događaj u tekst poruke prikladan za određeni kanal. Vidi {@link NotificationFactory}.
 */
public interface MessageFormatter {

    String format(ExpenseEvent event, Recipient recipient);
}
