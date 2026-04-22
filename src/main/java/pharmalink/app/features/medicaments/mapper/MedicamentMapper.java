package pharmalink.app.features.medicaments.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;

@Component
// Maps medication entities to patient-facing DTOs.
public class MedicamentMapper {

// Converts one medication entity into search response payload.
    public RechercheMedicamentResponse toSearchResponse(Medicament medication) {
        return RechercheMedicamentResponse.builder()
                .id(medication.getId())
                .name(medication.getNomCommercial())
                .dci(medication.getDci())
                .form(medication.getForme().name())
                .dosageAmount(medication.getDosage())
                .dosageUnit(medication.getUniteDosage())
                .genericMedicament(null)
                .genericOfId(null)
                .build();
    }
}


