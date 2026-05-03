package pharmalink.app.features.medicaments.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Ce DTO represente une carte medicament visible par le patient.
public class RechercheMedicamentResponse {

    private Long id;
    private String name;
    private String dci;
    private String form;
    private String dosageAmount;
    private String dosageUnit;
    private Boolean genericMedicament;
    private Long genericOfId;
    // Ce champ transporte tous les IDs equivalents disponibles pour la recherche pharmacies.
    private List<Long> allIds;
}
