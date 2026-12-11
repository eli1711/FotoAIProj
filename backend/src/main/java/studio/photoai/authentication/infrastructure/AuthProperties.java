package studio.photoai.authentication.infrastructure;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;

@Validated
@ConfigurationProperties("photoai.auth")
public record AuthProperties(@NotBlank String issuer, @NotBlank String jwksUri, @NotBlank String audience) {
    public AuthProperties {
        requireSecureEndpoint(issuer);
        requireSecureEndpoint(jwksUri);
    }
    private static void requireSecureEndpoint(String value) {
        if (value == null) throw new IllegalArgumentException("Auth endpoint is required");
        var uri = URI.create(value);
        boolean loopback = "127.0.0.1".equals(uri.getHost()) || "localhost".equals(uri.getHost()) || "[::1]".equals(uri.getHost());
        if (uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null ||
            !("https".equals(uri.getScheme()) || ("http".equals(uri.getScheme()) && loopback))) {
            throw new IllegalArgumentException("Auth endpoints require HTTPS (loopback HTTP is development-only)");
        }
    }
}

