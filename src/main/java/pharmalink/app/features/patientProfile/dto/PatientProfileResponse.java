package pharmalink.app.features.patientProfile.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents the full patient profile payload returned by patient profile endpoints.
public class PatientProfileResponse {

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
