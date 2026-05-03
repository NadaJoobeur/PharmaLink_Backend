package pharmalink.app.features.medicaments.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;

@Component
// Ce mapper convertit un medicament en carte exploitable par le front patient.
public class MedicamentMapper {

    // Cette methode retourne une carte avec tous les IDs equivalents disponibles.
    public RechercheMedicamentResponse toSearchResponse(Medicament medication, List<Long> allIds) {
        return RechercheMedicamentResponse.builder()
                .id(medication.getId())
                .name(medication.getNomCommercial())
                .dci(medication.getDci())
                .form(medication.getForme().name())
                .dosageAmount(medication.getDosage())
                .dosageUnit(medication.getUniteDosage())
                .genericMedicament(null)
                .genericOfId(null)
                .allIds(allIds)
                .build();
    }
}
