package hr.algebra.costsplittingbackend.notification;

import java.time.Instant;
import java.util.UUID;

/* In-app obavijest kako je vidi korisnik (Developer 4). Serijalizira se u JSON za frontend. */
public record Notification(UUID id, String message, boolean read, Instant createdAt) {}
