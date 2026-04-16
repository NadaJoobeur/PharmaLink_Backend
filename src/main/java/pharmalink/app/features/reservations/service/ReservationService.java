package pharmalink.app.features.reservations.service;

import java.util.List;
import pharmalink.app.features.reservations.dto.CreerReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;

// Declares reservation operations exposed through patient API.
public interface ReservationService {

    /**
     * Creates a reservation for the authenticated patient.
     */
    ReservationResponse createReservation(CreerReservationRequest request);

    /**
     * Returns all reservations for the authenticated patient.
     */
    List<ReservationResponse> getReservations();

    /**
     * Returns one reservation by identifier for the authenticated patient.
     */
    ReservationResponse getReservationById(String reservationId);

    /**
     * Updates reservation status for the authenticated patient.
     */
    ReservationResponse updateStatutReservation(String reservationId, MettreAJourStatutReservationRequest request);
}


