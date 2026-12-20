package hr.algebra.costsplittingbackend.notification;

import java.util.UUID;

/*
 * Događaj o kojem se obavještavaju promatrači (obrazac Observer, [Developer 4]).
 *
 * Nepromjenjiv record koji nosi SVE što promatrači trebaju (tko, što, u kojoj grupi, koliko),
 * tako da im ne treba pristup bazi ni ExpenseServiceu. To je ključno za slabu povezanost:
 * Developer 3 (troškovi) poznaje samo ovaj record i {@link ExpenseEventPublisher}, a ne zna
 * da postoje obavijesti, email ni audit.
 */
public record ExpenseEvent(Type type, UUID expenseId, UUID groupId, UUID actorId, String actorName,
                           String description, long totalCents) {

    public enum Type { CREATED, CONFIRMED, SETTLED }
}
