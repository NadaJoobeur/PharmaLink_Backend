package pharmalink.app.features.medicaments.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;

@Component
// Maps medication entities to patient-facing DTOs.
public class MedicamentMapper {

// Converts one medication entity into search response payload.
    public RechercheMedicamentResponse toSearchResponse(Medicament medication) {
        Long genericOfId = medication.getGenericOf() == null ? null : medication.getGenericOf().getId();

        return RechercheMedicamentResponse.builder()
                .id(medication.getId())
                .name(medication.getName())
                .dci(medication.getDci())
                .form(medication.getForm().name())
                .dosageAmount(medication.getDosageAmount())
                .dosageUnit(medication.getDosageUnit())
                .genericMedicament(medication.getGenericMedicament())
                .genericOfId(genericOfId)
                .build();
    }
}


