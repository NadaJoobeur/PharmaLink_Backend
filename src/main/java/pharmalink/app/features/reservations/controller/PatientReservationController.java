package pharmalink.app.features.reservations.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.reservations.dto.CreerReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;
import pharmalink.app.features.reservations.service.ReservationService;

@RestController
@RequestMapping("/api/patient/reservations")
@RequiredArgsConstructor
// Exposes patient reservation API endpoints.
public class PatientReservationController {

    private final ReservationService reservationService;

    @PostMapping
// Creates a reservation for the authenticated patient.
    public ResponseEntity<ReservationResponse> createReservation(
            @Valid @RequestBody CreerReservationRequest request
    ) {
        ReservationResponse response = reservationService.createReservation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
// Returns all reservations of the authenticated patient.
    public ResponseEntity<List<ReservationResponse>> getReservations() {
        return ResponseEntity.ok(reservationService.getReservations());
    }

    @GetMapping("/{reservationId}")
// Returns one reservation by identifier for the authenticated patient.
    public ResponseEntity<ReservationResponse> getReservationById(@PathVariable String reservationId) {
        return ResponseEntity.ok(reservationService.getReservationById(reservationId));
    }

    @PatchMapping("/{reservationId}/status")
// Updates reservation status for the authenticated patient.
    public ResponseEntity<ReservationResponse> updateStatutReservation(
            @PathVariable String reservationId,
            @Valid @RequestBody MettreAJourStatutReservationRequest request
    ) {
        ReservationResponse response = reservationService.updateStatutReservation(reservationId, request);
        return ResponseEntity.ok(response);
    }
}


