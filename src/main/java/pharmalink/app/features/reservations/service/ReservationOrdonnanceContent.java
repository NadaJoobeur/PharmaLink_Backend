package pharmalink.app.features.reservations.service;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

// Encapsule le contenu HTTP d'une ordonnance associee a une reservation.
public record ReservationOrdonnanceContent(
        Resource resource,
        MediaType mediaType,
        String fileName
) {
}
