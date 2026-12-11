package studio.photoai.shared.infrastructure;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

@Configuration
class ApiConfiguration {
    @Bean OpenAPI openApi() {
        return new OpenAPI().components(new Components().addSecuritySchemes("bearerAuth",
            new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(studio.photoai.shared.domain.ApplicationFailure.class)
    ResponseEntity<ProblemDetail> domainFailure(studio.photoai.shared.domain.ApplicationFailure error) {
        return ResponseEntity.status(error.status()).body(ProblemDetail.forStatusAndDetail(org.springframework.http.HttpStatusCode.valueOf(error.status()),error.getMessage()));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ProblemDetail> invalidArgument(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Invalid request parameters"));
    }
    @ExceptionHandler({MethodArgumentNotValidException.class,HttpMessageNotReadableException.class})
    ResponseEntity<ProblemDetail> invalidInput(Exception exception) {
        var detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Invalid request fields");
        detail.setTitle("Validation failed");
        return ResponseEntity.badRequest().body(detail);
    }
}

