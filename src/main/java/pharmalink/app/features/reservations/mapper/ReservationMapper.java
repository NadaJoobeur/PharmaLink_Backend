package pharmalink.app.features.reservations.mapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.reservations.model.LigneReservation;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.StatutReservation;
import pharmalink.app.features.reservations.dto.LigneReservationResponse;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.dto.ReservationStatusHistoryEntryResponse;

@Component
// Transforme les entités Reservation en DTOs de réponse API pour les vues patient et pharmacie.
public class ReservationMapper {

    /**
     * Convertit une entité Reservation en ReservationResponse complète.
     * Alimente les informations patient (vue pharmacie) et le dosage de chaque ligne médicament.
     */
    public ReservationResponse toResponse(Reservation reservation) {
        List<LigneReservationResponse> items = reservation.getItems().stream()
                .map(this::toLigneResponse)
                .toList();

        List<ReservationStatusHistoryEntryResponse> historique = construireHistorique(reservation);

        Patient patient = reservation.getPatient();

        return ReservationResponse.builder()
            .reservationId(reservation.getId())
            .pharmacyId(reservation.getPharmacie().getId())
            .pharmacyName(reservation.getPharmacie().getNom())
            .pharmacyCity(reservation.getPharmacie().getVille()) // ← ligne ajoutée
            .patientName(patient.getPrenom() + " " + patient.getNom())
            .patientPhone(patient.getTelephone())
            .patientEmail(patient.getEmail())
            .status(reservation.getStatus().toApiValue())
            .hasOrdonnance(reservation.getHasOrdonnance())
            .ordonnanceId(reservation.getOrdonnance() == null ? null : reservation.getOrdonnance().getId())
            .ordonnanceImageUrl(reservation.getOrdonnance() == null ? null : reservation.getOrdonnance().getImageUrl())
            .createdAt(reservation.getCreatedAt())
            .updatedAt(reservation.getUpdatedAt())
            .expiresAt(reservation.getExpiresAt())
            .confirmedAt(reservation.getConfirmedAt())
            .refusalReason(reservation.getRefusalReason())
            .statusHistory(historique)
            .medications(items)
            .build();
    }

    /**
     * Mappe une ligne de réservation en DTO.
     * Combine le montant de dosage et l'unité en une chaîne lisible (ex : "500 mg").
     */
    private LigneReservationResponse toLigneResponse(LigneReservation ligne) {
        Medicament med = ligne.getMedicament();
        String dosageAffiche = construireDosage(med.getDosage(), med.getUniteDosage());

        return LigneReservationResponse.builder()
                .medicationId(med.getId())
                .medicationName(med.getNomCommercial())
                .dci(med.getDci())
                .laboratoire(med.getLaboratoire())
                .dosage(dosageAffiche)
                .quantity(ligne.getQuantity())
                .build();
    }

    /**
     * Construit une chaîne lisible depuis le dosage brut et son unité.
     * Retourne null si le dosage est absent, sans unité si l'unité est absente.
     */
    private String construireDosage(String dosage, String uniteDosage) {
        if (dosage == null || dosage.isBlank()) {
            return null;
        }
        if (uniteDosage == null || uniteDosage.isBlank()) {
            return dosage.trim();
        }
        return dosage.trim() + " " + uniteDosage.trim();
    }

    /**
     * Construit un historique de statuts lisible à partir des horodatages du cycle de vie.
     * Utilise confirmedAt (plus précis que updatedAt) pour l'entrée CONFIRMED quand disponible.
     */
    private List<ReservationStatusHistoryEntryResponse> construireHistorique(Reservation reservation) {
        List<ReservationStatusHistoryEntryResponse> historique = new ArrayList<>();

        // Entrée initiale — toujours présente : création de la réservation.
        historique.add(ReservationStatusHistoryEntryResponse.builder()
                .status(StatutReservation.PENDING.toApiValue())
                .date(reservation.getCreatedAt())
                .note("réservation créée")
                .build());

        // Ajout d'une entrée pour chaque transition depuis PENDING.
        if (reservation.getStatus() != StatutReservation.PENDING && reservation.getUpdatedAt() != null) {
            String note = resoudreNoteStatut(reservation.getStatus(), reservation.getRefusalReason());

            // Préférer confirmedAt quand disponible — plus précis que updatedAt.
            LocalDateTime dateStatut = reservation.getStatus() == StatutReservation.CONFIRMED
                    && reservation.getConfirmedAt() != null
                    ? reservation.getConfirmedAt()
                    : reservation.getUpdatedAt();

            historique.add(ReservationStatusHistoryEntryResponse.builder()
                    .status(reservation.getStatus().toApiValue())
                    .date(dateStatut)
                    .note(note)
                    .build());
        }

        return historique;
    }

    // Retourne une note lisible pour chaque statut terminal de l'historique.
    private String resoudreNoteStatut(StatutReservation statut, String motifRefus) {
        return switch (statut) {
            case CONFIRMED  -> "réservation confirmée par la pharmacie";
            case REFUSED    -> (motifRefus != null && !motifRefus.isBlank())
                                ? "refusée : " + motifRefus
                                : "réservation refusée par la pharmacie";
            case CANCELLED  -> "réservation annulée par le patient";
            case EXPIRED    -> "réservation expirée";
            case RETRIEVED  -> "médicaments récupérés en pharmacie";
            default         -> "statut mis à jour";
        };
    }
}
