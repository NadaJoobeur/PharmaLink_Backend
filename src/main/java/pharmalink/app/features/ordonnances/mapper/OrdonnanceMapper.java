package pharmalink.app.features.ordonnances.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.features.ordonnances.dto.MedicamentExtraitResponse;
import pharmalink.app.features.ordonnances.dto.OrdonnanceResponse;

@Component
// Maps ordonnance entities into API responses.
public class OrdonnanceMapper {

// Converts one ordonnance and extracted lines to response payload.
    public OrdonnanceResponse toResponse(Ordonnance ordonnance) {
        List<MedicamentExtraitResponse> medications = ordonnance.getMedicamentExtraits().stream()
                .map(extracted -> MedicamentExtraitResponse.builder()
                        .id(extracted.getId())
                        .medicationId(extracted.getMedicament() == null ? null : extracted.getMedicament().getId())
                        .detectedName(extracted.getDetectedName())
                        .detectedDosage(extracted.getDetectedDosage())
                        .confidence(extracted.getConfidence())
                        .build())
                .toList();

        return OrdonnanceResponse.builder()
                .id(ordonnance.getId())
                .reservationId(ordonnance.getReservation() == null ? null : ordonnance.getReservation().getId())
                .imageUrl(ordonnance.getImageUrl())
                .status(ordonnance.getStatus().name())
                .extractedText(ordonnance.getExtractedText())
                .createdAt(ordonnance.getCreatedAt())
                .updatedAt(ordonnance.getUpdatedAt())
                .medications(medications)
                .build();
    }
}


