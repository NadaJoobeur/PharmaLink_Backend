package pharmalink.app.features.reservations.service;

import java.util.List;
import pharmalink.app.features.reservations.dto.CreerReservationRequest;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;

// Declares reservation operations exposed through shared authenticated API.
public interface ReservationService {

    /**
     * Creates a reservation for the authenticated patient.
     */
    ReservationResponse createReservation(CreerReservationRequest request);

    /**
     * Returns reservations visible to the authenticated user.
     */
    List<ReservationResponse> getReservations();

    /**
     * Returns one reservation by identifier when visible to authenticated user.
     */
    ReservationResponse getReservationById(String reservationId);

    /**
     * Returns the ordonnance image content for one reservation when accessible.
     */
    ReservationOrdonnanceContent getOrdonnanceImage(String reservationId);

    /**
     * Updates reservation status when authorized for authenticated user.
     */
    ReservationResponse updateStatutReservation(
            String reservationId,
            MettreAJourStatutReservationRequest request
    );

    /**
     * Deletes one reservation when authorized for authenticated user.
     */
    void deleteReservation(String reservationId);

    /**
     * Expires confirmed reservations whose deadline has passed.
     */
    int expireConfirmedReservationsAutomatically();
}
