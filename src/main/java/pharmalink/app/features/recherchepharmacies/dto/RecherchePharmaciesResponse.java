package pharmalink.app.features.recherchepharmacies.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one pharmacy item returned by patient search.
public class RecherchePharmaciesResponse {

    private Long pharmacyId;
    private String name;
    private String phone;
    private String city;
    private String address;
    private Double latitude;
    private Double longitude;
    private Boolean open;
    private String hours;
    private Double distanceKm;
    private List<DisponibiliteMedicamentPharmacieResponse> medications;
}


