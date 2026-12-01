package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.auth.dto.*;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.UserRepository;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegistrationService registration;
    private final AuthService auth;
    private final UserRepository users;

    public AuthController(RegistrationService registration, AuthService auth, UserRepository users) {
        this.registration = registration;
        this.auth = auth;
        this.users = users;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(registration.register(request)));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return auth.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        auth.logout(request.refreshToken());
    }

    @PostMapping("/oauth/google")
    public AuthResponse google(@Valid @RequestBody OAuthLoginRequest request) {
    return auth.loginWithOAuth(SocialProvider.GOOGLE, request);
    }

    @PostMapping("/oauth/apple")
    public AuthResponse apple(@Valid @RequestBody OAuthLoginRequest request) {
    return auth.loginWithOAuth(SocialProvider.APPLE, request);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return users.findById(UUID.fromString(jwt.getSubject())).map(UserResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Neautoriziran pristup."));
    }
}