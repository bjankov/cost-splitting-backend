package hr.algebra.costsplittingbackend.auth.dto;

import hr.algebra.costsplittingbackend.user.User;
import java.util.UUID;

public record UserResponse(UUID id, String email, String phone, String fullName) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getPhone(), u.getFullName());
    }
}