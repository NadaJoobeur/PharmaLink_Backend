package pharmalink.app.common.exception;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import pharmalink.app.features.ocr.client.OcrClientException;

/**convertir les exceptions en réponses HTTP propres*/
@RestControllerAdvice
// Convertit les exceptions applicatives en reponses HTTP homogenes.
public class GlobalExceptionHandler {

    @ExceptionHandler(AdminNotFoundException.class)
    // Retourne une reponse 404 quand un administrateur est introuvable.
    public ResponseEntity<Map<String, Object>> handleAdminNotFound(AdminNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.NOT_FOUND.value(),
                "error", "Admin Not Found",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(InvalidTempTokenException.class)
    // Retourne une reponse 401 quand le token temporaire est invalide.
    public ResponseEntity<Map<String, Object>> handleInvalidTempToken(InvalidTempTokenException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.UNAUTHORIZED.value(),
                "error", "Invalid Temporary Token",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(InvalidTotpCodeException.class)
    // Retourne une reponse 401 quand le code TOTP est invalide.
    public ResponseEntity<Map<String, Object>> handleInvalidTotpCode(InvalidTotpCodeException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.UNAUTHORIZED.value(),
                "error", "Invalid TOTP Code",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    // Retourne une reponse 404 quand une ressource metier est introuvable.
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.NOT_FOUND.value(),
                "error", "Resource Not Found",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(BadRequestException.class)
    // Retourne une reponse 400 pour les requetes metier invalides.
    public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.BAD_REQUEST.value(),
                "error", "Bad Request",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(UnauthorizedException.class)
    // Retourne une reponse 401 pour les acces non autorises.
    public ResponseEntity<Map<String, Object>> handleUnauthorized(UnauthorizedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.UNAUTHORIZED.value(),
                "error", "Unauthorized",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(ConflictException.class)
    // Retourne une reponse 409 quand une action entre en conflit avec l'etat courant.
    public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.CONFLICT.value(),
                "error", "Conflict",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    // Retourne une reponse 400 avec le detail des erreurs de validation.
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        fieldError -> fieldError.getField(),
                        fieldError -> fieldError.getDefaultMessage() == null ? "Invalid value" : fieldError.getDefaultMessage(),
                        (first, second) -> first
                ));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.BAD_REQUEST.value(),
                "error", "Validation Error",
                "message", "Request validation failed",
                "details", fieldErrors
        ));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    // Retourne une reponse 400 quand un fichier depasse la taille autorisee.
    public ResponseEntity<Map<String, Object>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.BAD_REQUEST.value(),
                "error", "Upload Too Large",
                "message", "Un document depasse la taille maximale autorisee de 5 Mo"
        ));
    }

    @ExceptionHandler(OcrClientException.class)
    // Retourne une reponse 503 quand le traitement OCR ne peut pas aboutir.
    public ResponseEntity<Map<String, Object>> handleOcrClient(OcrClientException ex) {
        String message = ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : "Impossible d'analyser l'ordonnance pour le moment.";

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                "error", "OCR Service Unavailable",
                "message", message
        ));
    }

    @ExceptionHandler(RuntimeException.class)
    // Retourne une reponse generique pour les erreurs runtime non typees.
    public ResponseEntity<Map<String, Object>> handleRuntime(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.BAD_REQUEST.value(),
                "error", "Runtime Error",
                "message", ex.getMessage() != null ? ex.getMessage() : "Unexpected runtime error"
        ));
    }

    @ExceptionHandler(Exception.class)
    // Fallback pour les exceptions checked non interceptees (ex : IOException du broker SSE).
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "timestamp", LocalDateTime.now(),
                "status", HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "error", "Internal Server Error",
                "message", ex.getMessage() != null ? ex.getMessage() : "Unexpected error"
        ));
    }
}