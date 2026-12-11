package hr.algebra.costsplittingbackend.group;

import java.util.UUID;

/*
 * Član grupe s podacima potrebnim drugim modulima:
 * ime (prikaz u UI-ju i u porukama obavijesti) i email (kanal EMAIL u notifikacijama).
 * email može biti null (korisnik se registrirao samo telefonom).
 */
public record GroupMember(UUID userId, String fullName, String email) {}
