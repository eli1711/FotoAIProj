package studio.photoai.photographer.infrastructure;

import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import studio.photoai.photographer.application.PhotographerService;
import studio.photoai.photographer.domain.PhotographerProfile;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/v1/photographers")
@SecurityRequirement(name="bearerAuth")
public class PhotographerController {
    private final PhotographerService service;
    public PhotographerController(PhotographerService service) { this.service = service; }
    public record UpdateProfile(@NotBlank @Size(max=160) String displayName, @NotNull @Size(max=160) String businessName) {}
    @GetMapping("/me")
    public PhotographerProfile me(@AuthenticationPrincipal Jwt token) { return service.me(UUID.fromString(token.getSubject())); }
    @PatchMapping("/me")
    public PhotographerProfile update(@AuthenticationPrincipal Jwt token, @Valid @RequestBody UpdateProfile input) {
        return service.update(UUID.fromString(token.getSubject()), input.displayName(), input.businessName());
    }
}

