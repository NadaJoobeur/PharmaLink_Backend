package pharmalink.app.features.patientProfile.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Represents profile update request fields for the authenticated patient.
public class UpdatePatientProfileRequest {

    @NotBlank(message = "firstName is required")
    private String firstName;

    @NotBlank(message = "lastName is required")
    private String lastName;

    @NotBlank(message = "email is required")
    @Email(message = "email must be valid")
    private String email;

    @NotBlank(message = "phone is required")
    private String phone;

    @NotBlank(message = "birthDate is required")
    private String birthDate;

    @NotBlank(message = "address is required")
    private String address;

    @NotBlank(message = "city is required")
    private String city;

    @NotBlank(message = "postalCode is required")
    private String postalCode;

    private String currentPassword;

    @Size(min = 6, message = "newPassword must have at least 6 characters")
    private String newPassword;

    private String confirmPassword;
}
