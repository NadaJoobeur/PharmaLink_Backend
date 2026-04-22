package pharmalink.app.features.profil.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents patient profile payload returned by API.
public class ProfilPatientResponse {

    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String birthDate;
    private String address;
    private String city;
    private String postalCode;
    private Double latitude;
    private Double longitude;
}


