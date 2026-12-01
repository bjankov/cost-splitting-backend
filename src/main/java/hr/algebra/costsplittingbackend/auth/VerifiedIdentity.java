package hr.algebra.costsplittingbackend.auth;

public record VerifiedIdentity(String subject, String email, boolean emailVerified, String name) {}