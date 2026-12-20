package hr.algebra.costsplittingbackend.settlement;

import java.util.UUID;

/*
 * Jedna uplata koja podmiruje dug (Developer 4): "from" plaća "to" iznos u centima.
 * Rezultat {@link DebtSimplifier}a.
 */
public record Transfer(UUID from, UUID to, long amountCents) {}
