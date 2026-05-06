package pharmalink.app.features.patientProfile.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Transporte le profil patient vers le frontend.
public class PatientProfileResponse {

    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String birthDate;
    private String buildingNumber;
    private String street;
    private String address;
    private String city;
    private String postalCode;
    private Double latitude;
    private Double longitude;
}
