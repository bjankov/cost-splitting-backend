package hr.algebra.costsplittingbackend.group;

import java.util.UUID;

/*
 * Domenski zapis grupe (Developer 3). Nepromjenjiv record bez ikakvog framework-a:
 * baza -> GroupRepository -> ovaj record -> GroupService/Controller.
 */
public record ExpenseGroup(UUID id, String name, UUID ownerId) {}
