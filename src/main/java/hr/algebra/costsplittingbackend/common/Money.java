package hr.algebra.costsplittingbackend.common;

/*
 * Pomoćna klasa (nije design pattern): formatiranje iznosa u centima za poruke/obavijesti.
 * Cijeli sustav računa u centima (long) da se izbjegnu pogreške zaokruživanja s double/float;
 * tek pri ispisu korisniku pretvaramo u "12,50 EUR".
 */
public final class Money {

    private Money() {}

    public static String format(long cents) {
        long abs = Math.abs(cents);
        String sign = cents < 0 ? "-" : "";
        return "%s%d,%02d EUR".formatted(sign, abs / 100, abs % 100);
    }
}
