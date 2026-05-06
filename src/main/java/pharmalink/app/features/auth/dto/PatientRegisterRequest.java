package pharmalink.app.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.features.auth.validation.PasswordRules;

@Getter
@Setter
// Transporte les données du register patient.
public class PatientRegisterRequest {

    private static final String POSTAL_CODE_REGEX = "\\d{4}";

    private static final String BUILDING_NUMBER_REGEX = "^[0-9A-Za-z\\-/ ]*$";

    @NotBlank(message = "firstName is required")
    private String firstName;

    @NotBlank(message = "lastName is required")
    private String lastName;

    @NotBlank(message = "email is required")
    @Email(message = "email format is invalid")
    private String email;

    @NotBlank(message = "phone is required")
    private String phone;

    @NotBlank(message = "password is required")
    @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE)
    private String password;

    @NotBlank(message = "confirmPassword is required")
    private String confirmPassword;

    @Pattern(regexp = BUILDING_NUMBER_REGEX, message = "buildingNumber contains invalid characters")
    private String buildingNumber;

    @NotBlank(message = "street is required")
    private String street;

    @NotBlank(message = "city is required")
    private String city;

    @NotBlank(message = "postalCode is required")
    @Pattern(regexp = POSTAL_CODE_REGEX, message = "postalCode must contain exactly 4 digits")
    private String postalCode;

    @NotNull(message = "latitude is required")
    private Double latitude;

    @NotNull(message = "longitude is required")
    private Double longitude;
}
