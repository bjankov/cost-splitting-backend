package hr.algebra.costsplittingbackend.notification;

/*
 * OBRAZAC: Abstract Factory - AbstractProduct #1 (formatiranje)
 * Pretvara događaj u tekst poruke prikladan za određeni kanal. Vidi {@link NotificationFactory}.
 */
public interface MessageFormatter {

    String format(ExpenseEvent event, Recipient recipient);
}
