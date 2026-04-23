package pharmalink.app.features.patientProfile.mapper;

import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.features.patientProfile.dto.PatientProfileResponse;

@Component
// Maps patient entities to patient profile response DTOs.
public class PatientProfileMapper {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    // Converts one patient account into a full profile response payload.
    public PatientProfileResponse toResponse(Patient patient) {
        String birthDate = patient.getBirthDate() == null ? null : patient.getBirthDate().format(DATE_FORMATTER);

        return PatientProfileResponse.builder()
                .firstName(patient.getPrenom())
                .lastName(patient.getNom())
                .email(patient.getEmail())
                .phone(patient.getTelephone())
                .birthDate(birthDate)
                .address(patient.getAddress())
                .city(patient.getCity())
                .postalCode(patient.getPostalCode())
                .latitude(patient.getLatitude())
                .longitude(patient.getLongitude())
                .build();
    }
}
