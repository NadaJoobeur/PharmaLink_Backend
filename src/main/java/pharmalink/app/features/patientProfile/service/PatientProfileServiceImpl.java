package pharmalink.app.features.patientProfile.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.repository.PatientRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.patientProfile.dto.PatientProfileResponse;
import pharmalink.app.features.patientProfile.dto.UpdatePatientLocationRequest;
import pharmalink.app.features.patientProfile.dto.UpdatePatientProfileRequest;
import pharmalink.app.features.patientProfile.mapper.PatientProfileMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements patient profile retrieval, profile update and location update logic.
public class PatientProfileServiceImpl implements PatientProfileService {

    private final CurrentUserService currentUserService;
    private final PatientRepository patientRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final PatientProfileMapper patientProfileMapper;

    @Override
    @Transactional(readOnly = true)
    // Returns profile data for the currently authenticated patient.
    public PatientProfileResponse getProfile() {
        return patientProfileMapper.toResponse(currentUserService.getAuthenticatedPatient());
    }

    @Override
    @Transactional
    // Met à jour le profil patient connecté.
    public PatientProfileResponse updateProfile(UpdatePatientProfileRequest request) {
        Patient patient = currentUserService.getAuthenticatedPatient();

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (!normalizedEmail.equalsIgnoreCase(patient.getEmail())
                && utilisateurRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account already exists with this email.");
        }

        patient.setPrenom(request.getFirstName().trim());
        patient.setNom(request.getLastName().trim());
        patient.setEmail(normalizedEmail);
        patient.setTelephone(request.getPhone().trim());
        patient.setBirthDate(parseBirthDate(request.getBirthDate()));
        patient.setAddress(composePatientAddress(request.getBuildingNumber(), request.getStreet()));
        patient.setCity(request.getCity().trim());
        patient.setPostalCode(request.getPostalCode().trim());

        handlePasswordChange(patient, request);

        Patient updatedPatient = patientRepository.save(patient);
        return patientProfileMapper.toResponse(updatedPatient);
    }

    @Override
    @Transactional
    // Updates patient coordinates and returns the refreshed full profile.
    public PatientProfileResponse updateLocation(UpdatePatientLocationRequest request) {
        Patient updatedPatient = updateLocationEntity(request);
        return patientProfileMapper.toResponse(updatedPatient);
    }

    @Override
    @Transactional
    // Updates patient coordinates while preserving the legacy message response contract.
    public MessageResponse updateLocationMessage(UpdatePatientLocationRequest request) {
        updateLocationEntity(request);
        return new MessageResponse("Position enregistree avec succes");
    }

    // Applies location validation and persists coordinates for the current patient.
    private Patient updateLocationEntity(UpdatePatientLocationRequest request) {
        Patient patient = currentUserService.getAuthenticatedPatient();

        validateCoordinates(request.getLatitude(), request.getLongitude());

        patient.setLatitude(request.getLatitude());
        patient.setLongitude(request.getLongitude());

        return patientRepository.save(patient);
    }

    // Parses ISO date string from request contract.
    private LocalDate parseBirthDate(String birthDate) {
        try {
            return LocalDate.parse(birthDate.trim());
        } catch (DateTimeParseException exception) {
            throw new BadRequestException("birthDate must follow yyyy-MM-dd format");
        }
    }

    // Applies conditional password update validation rules.
    private void handlePasswordChange(Patient patient, UpdatePatientProfileRequest request) {
        boolean hasNewPassword = hasText(request.getNewPassword());
        boolean hasCurrentPassword = hasText(request.getCurrentPassword());
        boolean hasConfirmPassword = hasText(request.getConfirmPassword());

        if (!hasNewPassword && !hasCurrentPassword && !hasConfirmPassword) {
            return;
        }

        if (!hasNewPassword) {
            throw new BadRequestException("newPassword is required when changing password");
        }
        if (!hasCurrentPassword) {
            throw new BadRequestException("currentPassword is required when changing password");
        }
        if (!hasConfirmPassword) {
            throw new BadRequestException("confirmPassword is required when changing password");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("confirmPassword must equal newPassword");
        }
        if (!passwordEncoder.matches(request.getCurrentPassword(), patient.getPassword())) {
            throw new BadRequestException("currentPassword is invalid");
        }

        patient.setPassword(passwordEncoder.encode(request.getNewPassword()));
    }

    // Validates latitude and longitude boundaries.
    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            throw new BadRequestException("latitude and longitude are required");
        }

        if (latitude < -90 || latitude > 90) {
            throw new BadRequestException("latitude must be between -90 and 90");
        }

        if (longitude < -180 || longitude > 180) {
            throw new BadRequestException("longitude must be between -180 and 180");
        }
    }

    // Checks if a string contains at least one non-whitespace character.
    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
        // Concatène numéro bâtiment et rue.
    private String composePatientAddress(String buildingNumber, String street) {
        String normalizedBuildingNumber = trimToEmpty(buildingNumber);
        String normalizedStreet = trimToEmpty(street);

        if (normalizedBuildingNumber.isBlank()) {
            return normalizedStreet;
        }

        return normalizedBuildingNumber + " " + normalizedStreet;
    }

    // Nettoie une chaîne nullable.
    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

}
