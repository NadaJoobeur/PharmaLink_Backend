package pharmalink.app.features.recherchepharmacies.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents availability of one medication in a pharmacy result row.
public class DisponibiliteMedicamentPharmacieResponse {

    private Long medicationId;
    private String medicationName;
    private Integer stock;
    private Boolean available;
}


