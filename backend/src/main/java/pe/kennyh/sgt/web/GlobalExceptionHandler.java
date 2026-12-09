package pe.kennyh.sgt.web;

import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Respuestas de error uniformes. Nunca se devuelven trazas internas al cliente (OWASP A05).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record ApiError(LocalDateTime timestamp, int status, String error, String mensaje, List<String> detalles) {
        static ResponseEntity<ApiError> of(HttpStatus status, String mensaje, List<String> detalles) {
            return ResponseEntity.status(status)
                    .body(new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(), mensaje, detalles));
        }
    }

    @ExceptionHandler(EntityNotFoundException.class)
    ResponseEntity<ApiError> noEncontrado(EntityNotFoundException e) {
        return ApiError.of(HttpStatus.NOT_FOUND, e.getMessage(), List.of());
    }

    @ExceptionHandler({IllegalStateException.class, IllegalArgumentException.class})
    ResponseEntity<ApiError> reglaDeNegocio(RuntimeException e) {
        return ApiError.of(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validacion(MethodArgumentNotValidException e) {
        List<String> detalles = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .toList();
        return ApiError.of(HttpStatus.BAD_REQUEST, "Datos de entrada inválidos", detalles);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> tipoInvalido(MethodArgumentTypeMismatchException e) {
        return ApiError.of(HttpStatus.BAD_REQUEST, "Parámetro inválido: " + e.getName(), List.of());
    }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    ResponseEntity<ApiError> credenciales(RuntimeException e) {
        // Mensaje genérico para no revelar si el usuario existe.
        return ApiError.of(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos", List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> prohibido(AccessDeniedException e) {
        return ApiError.of(HttpStatus.FORBIDDEN, "No tiene permisos para esta operación", List.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> inesperado(Exception e) {
        log.error("Error no controlado", e);
        return ApiError.of(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado", List.of());
    }
}
