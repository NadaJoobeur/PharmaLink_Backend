package pharmalink.app.features.patientProfile.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Valide la mise à jour du profil patient.
public class UpdatePatientProfileRequest {

    private static final String POSTAL_CODE_REGEX = "\\d{4}";

    private static final String BUILDING_NUMBER_REGEX = "^[0-9A-Za-z\\-/ ]*$";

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

    @Pattern(regexp = BUILDING_NUMBER_REGEX, message = "buildingNumber contains invalid characters")
    private String buildingNumber;

    @NotBlank(message = "street is required")
    private String street;

    @NotBlank(message = "city is required")
    private String city;

    @NotBlank(message = "postalCode is required")
    @Pattern(regexp = POSTAL_CODE_REGEX, message = "postalCode must contain exactly 4 digits")
    private String postalCode;

    private String currentPassword;

    @Size(min = 6, message = "newPassword must have at least 6 characters")
    private String newPassword;

    private String confirmPassword;
}
