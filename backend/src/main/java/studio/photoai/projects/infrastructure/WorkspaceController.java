package studio.photoai.projects.infrastructure;

import java.net.URI;
import java.time.LocalDate;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import studio.photoai.projects.domain.*;
import studio.photoai.projects.application.WorkspaceService;
import studio.photoai.shared.domain.CursorPage;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name="bearerAuth")
public class WorkspaceController {
    private final WorkspaceService service;
    public WorkspaceController(WorkspaceService service){this.service=service;}
    public record ProjectInput(@NotBlank @Size(max=160) String name,@Size(max=4000) String description,
        LocalDate eventDate,@NotBlank @Size(max=80) String category,UUID sourceRef,@Valid ExportInput exportSettings) {
        Project.Draft draft(){return new Project.Draft(name,description,eventDate,category,sourceRef,exportSettings==null?null:exportSettings.options());}
    }
    public record ExportInput(@NotNull @Pattern(regexp="JPEG|PNG|TIFF") String format,@Min(1) @Max(100) int quality,
        @Min(1) @Max(100000) Integer maxWidth,@Min(1) @Max(100000) Integer maxHeight,boolean removeGps) {
        Project.ExportOptions options(){return new Project.ExportOptions(format,quality,maxWidth,maxHeight,removeGps);}
    }
    public record ArchiveInput(@NotNull Boolean archived){}
    public record DuplicateInput(@NotBlank @Size(max=160) String name){}
    public record ReadInput(@NotNull Boolean read){}
    private UUID owner(Jwt token){return UUID.fromString(token.getSubject());}
    private long revision(String value){
        if(value==null || !value.matches("\"[0-9]+\"")) throw new IllegalArgumentException("If-Match must contain a quoted revision");
        try{return Long.parseLong(value.substring(1,value.length()-1));}catch(NumberFormatException ex){throw new IllegalArgumentException("Invalid revision");}
    }
    @GetMapping("/projects")
    public CursorPage<Project> list(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false)String status,
        @RequestParam(defaultValue="30")int limit,@RequestParam(required=false)String cursor){return service.list(owner(jwt),status,limit,cursor);}
    @PostMapping("/projects")
    public ResponseEntity<Project> create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody ProjectInput input){
        var p=service.create(owner(jwt),input.draft());return ResponseEntity.created(URI.create("/api/v1/projects/"+p.id())).eTag("\""+p.revision()+"\"").body(p);
    }
    @GetMapping("/projects/{id}")
    public ResponseEntity<Project> get(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){
        var p=service.get(owner(jwt),id);return ResponseEntity.ok().eTag("\""+p.revision()+"\"").body(p);
    }
    @PatchMapping("/projects/{id}")
    public ResponseEntity<Project> update(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestHeader("If-Match")String version,@Valid @RequestBody ProjectInput input){
        var p=service.update(owner(jwt),id,revision(version),input.draft());return ResponseEntity.ok().eTag("\""+p.revision()+"\"").body(p);
    }
    @PostMapping("/projects/{id}/archive")
    public Project archive(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestHeader("If-Match")String version,@Valid @RequestBody ArchiveInput input){
        return service.archive(owner(jwt),id,revision(version),input.archived());
    }
    @PostMapping("/projects/{id}/duplicate")
    public ResponseEntity<Project> duplicate(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestHeader("If-Match")String version,@Valid @RequestBody DuplicateInput input){
        var p=service.duplicate(owner(jwt),id,revision(version),input.name());return ResponseEntity.created(URI.create("/api/v1/projects/"+p.id())).body(p);
    }
    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestHeader("If-Match")String version){
        service.delete(owner(jwt),id,revision(version));return ResponseEntity.noContent().build();
    }
    @GetMapping("/dashboard") public Map<String,Object> dashboard(@AuthenticationPrincipal Jwt jwt){return service.dashboard(owner(jwt));}
    @GetMapping("/activities") public List<WorkspaceStore.Activity> activities(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="30")int limit){return service.activities(owner(jwt),limit);}
    @GetMapping("/notifications") public List<WorkspaceStore.Notification> notifications(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="30")int limit){return service.notifications(owner(jwt),limit);}
    @PatchMapping("/notifications/{id}") public WorkspaceStore.Notification markRead(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody ReadInput input){return service.markRead(owner(jwt),id,input.read());}
}

