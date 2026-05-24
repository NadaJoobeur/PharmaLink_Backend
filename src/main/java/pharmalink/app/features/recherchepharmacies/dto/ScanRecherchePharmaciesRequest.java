package pharmalink.app.features.recherchepharmacies.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Ce DTO transporte la liste validee depuis le scan OCR.
@Getter
@Setter
@NoArgsConstructor
public class ScanRecherchePharmaciesRequest {

    private Double radiusKm;
    private Boolean onlyOpen;
    private Double patientLatitude;
    private Double patientLongitude;
    private List<String> medicationLabels = new ArrayList<>();
}

