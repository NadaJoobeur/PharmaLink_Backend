package pharmalink.app.features.reservations.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.reservations.dto.CreerReservationRequest;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.service.ReservationOrdonnanceContent;
import pharmalink.app.features.reservations.service.ReservationService;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
// Exposes shared reservation API endpoints.
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
// Creates a reservation for authenticated users authorized to create.
    public ResponseEntity<ReservationResponse> createReservation(
            @Valid @RequestBody CreerReservationRequest request
    ) {
        ReservationResponse response = reservationService.createReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
// Returns reservations visible to authenticated user scope.
    public ResponseEntity<List<ReservationResponse>> getReservations() {
        return ResponseEntity.ok(reservationService.getReservations());
    }

    @GetMapping("/{reservationId}")
// Returns one reservation by identifier when accessible to user scope.
    public ResponseEntity<ReservationResponse> getReservationById(@PathVariable String reservationId) {
        return ResponseEntity.ok(reservationService.getReservationById(reservationId));
    }

    @GetMapping("/{reservationId}/ordonnance")
// Returns the ordonnance image tied to the reservation when accessible to user scope.
    public ResponseEntity<Resource> getReservationOrdonnance(@PathVariable String reservationId) {
        ReservationOrdonnanceContent ordonnanceContent = reservationService.getOrdonnanceImage(reservationId);

        return ResponseEntity.ok()
                .contentType(ordonnanceContent.mediaType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + ordonnanceContent.fileName() + "\""
                )
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(ordonnanceContent.resource());
    }

    @PatchMapping("/{reservationId}/status")
// Updates reservation status when authorized by role and ownership scope.
    public ResponseEntity<ReservationResponse> updateStatutReservation(
            @PathVariable String reservationId,
            @Valid @RequestBody MettreAJourStatutReservationRequest request
    ) {
        ReservationResponse response = reservationService.updateStatutReservation(reservationId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{reservationId}")
// Deletes one reservation when authorized by role and ownership scope.
    public ResponseEntity<Void> deleteReservation(@PathVariable String reservationId) {
        reservationService.deleteReservation(reservationId);
        return ResponseEntity.noContent().build();
    }
}
