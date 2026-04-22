package pharmalink.app.features.profil.service;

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
import pharmalink.app.features.profil.dto.MettreAJourPositionPatientRequest;
import pharmalink.app.features.profil.dto.ProfilPatientResponse;
import pharmalink.app.features.profil.dto.MettreAJourProfilPatientRequest;
import pharmalink.app.features.profil.mapper.ProfilPatientMapper;
import pharmalink.app.features.shared.service.ProviderPatientConnecte;

@Service
@RequiredArgsConstructor
// Implements profile retrieval and update logic for patient accounts.
public class ProfilPatientServiceImpl implements ProfilPatientService {

    private final ProviderPatientConnecte currentPatientProvider;
    private final PatientRepository patientRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfilPatientMapper profileMapper;

    @Override
    @Transactional(readOnly = true)
// Returns profile data for currently authenticated patient.
    public ProfilPatientResponse getProfile() {
        return profileMapper.toResponse(currentPatientProvider.getAuthenticatedPatient());
    }

    @Override
    @Transactional
// Updates profile fields and optional password for authenticated patient.
    public ProfilPatientResponse updateProfile(MettreAJourProfilPatientRequest request) {
        Patient patient = currentPatientProvider.getAuthenticatedPatient();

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
        patient.setAddress(request.getAddress().trim());
        patient.setCity(request.getCity().trim());
        patient.setPostalCode(request.getPostalCode().trim());

        handlePasswordChange(patient, request);

        Patient updatedPatient = patientRepository.save(patient);
        return profileMapper.toResponse(updatedPatient);
    }

    @Override
    @Transactional
// Updates persisted patient coordinates used for pharmacy search.
    public ProfilPatientResponse updateLocation(MettreAJourPositionPatientRequest request) {
        Patient patient = currentPatientProvider.getAuthenticatedPatient();

        validateCoordinates(request.getLatitude(), request.getLongitude());

        patient.setLatitude(request.getLatitude());
        patient.setLongitude(request.getLongitude());

        Patient updatedPatient = patientRepository.save(patient);
        return profileMapper.toResponse(updatedPatient);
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
    private void handlePasswordChange(Patient patient, MettreAJourProfilPatientRequest request) {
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

// Validates latitude/longitude boundaries.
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
}


