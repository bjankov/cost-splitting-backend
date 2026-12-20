package hr.algebra.costsplittingbackend.notification;

import java.util.UUID;

/* Primatelj obavijesti (Developer 4). email može biti null; kanal EMAIL takvog preskače. */
public record Recipient(UUID userId, String email, String fullName) {}
