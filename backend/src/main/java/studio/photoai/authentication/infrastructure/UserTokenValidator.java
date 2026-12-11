package studio.photoai.authentication.infrastructure;

import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;

public final class UserTokenValidator implements OAuth2TokenValidator<Jwt> {
    private final String audience;
    public UserTokenValidator(String audience) { this.audience = audience; }
    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        boolean valid = token.getExpiresAt() != null && token.getIssuedAt() != null
            && token.getIssuedAt().isBefore(Instant.now().plusSeconds(30))
            && token.getAudience() != null && token.getAudience().contains(audience)
            && "authenticated".equals(token.getClaimAsString("role"));
        try {
            valid &= token.getSubject() != null &&
                UUID.fromString(token.getSubject()).toString().equalsIgnoreCase(token.getSubject());
        } catch (IllegalArgumentException ex) { valid = false; }
        return valid ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(
            new OAuth2Error("invalid_token", "Invalid user token", null));
    }
}

