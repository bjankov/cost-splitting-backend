package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.auth.dto.RegisterRequest;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.common.IdentifierNormalizer;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public RegistrationService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public User register(RegisterRequest req) {
        String email = IdentifierNormalizer.email(req.email());
        String phone = IdentifierNormalizer.phone(req.phone());

        if (email == null && phone == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CONTACT_REQUIRED",
                    "Unesite email ili broj telefona.");
        }
        if (email != null && users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Račun s ovim emailom već postoji.");
        }
        if (phone != null && users.existsByPhone(phone)) {
            throw new ApiException(HttpStatus.CONFLICT, "PHONE_TAKEN", "Račun s ovim telefonom već postoji.");
        }

        User user = User.withPassword(email, phone, encoder.encode(req.password()), req.fullName().trim());
        return users.save(user);
    }
}