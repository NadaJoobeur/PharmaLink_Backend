package pharmalink.app.features.reservations.scheduling;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pharmalink.app.features.reservations.service.ReservationService;

@Component
@RequiredArgsConstructor
// Lance periodiquement l expiration automatique des reservations confirmees.
public class ReservationExpirationScheduler {

    private final ReservationService reservationService;

    // Execute le traitement automatique selon la frequence configuree.
    @Scheduled(fixedDelayString = "${app.reservations.expiration.fixed-delay-ms:60000}")
    public void expireConfirmedReservations() {
        reservationService.expireConfirmedReservationsAutomatically();
    }
}
