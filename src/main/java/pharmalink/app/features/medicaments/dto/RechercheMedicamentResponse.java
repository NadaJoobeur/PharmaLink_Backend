package pharmalink.app.features.medicaments.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one medication row returned by patient search.
public class RechercheMedicamentResponse {

    private Long id;
    private String name;
    private String dci;
    private String form;
    private String dosageAmount;
    private String dosageUnit;
    private Boolean genericMedicament;
    private Long genericOfId;
}


