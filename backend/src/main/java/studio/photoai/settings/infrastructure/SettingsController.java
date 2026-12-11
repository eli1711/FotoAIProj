package studio.photoai.settings.infrastructure;

import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import studio.photoai.settings.application.PreferencesService;
import studio.photoai.settings.domain.UserPreferences;
import studio.photoai.settings.domain.UserPreferences.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/v1/settings")
@SecurityRequirement(name="bearerAuth")
public class SettingsController {
    private final PreferencesService service;
    public SettingsController(PreferencesService service) { this.service=service; }
    public record UpdatePreferences(@NotNull Theme theme,@NotNull PerformanceProfile performanceProfile) {}
    @GetMapping
    public UserPreferences get(@AuthenticationPrincipal Jwt token) { return service.get(UUID.fromString(token.getSubject())); }
    @PatchMapping
    public UserPreferences patch(@AuthenticationPrincipal Jwt token,@Valid @RequestBody UpdatePreferences input) {
        return service.save(UUID.fromString(token.getSubject()),new UserPreferences(input.theme(),input.performanceProfile()));
    }
}

