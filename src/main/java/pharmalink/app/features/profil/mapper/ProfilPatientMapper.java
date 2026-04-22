package pharmalink.app.features.profil.mapper;

import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.features.profil.dto.ProfilPatientResponse;

@Component
// Maps patient entities to profile response DTOs.
public class ProfilPatientMapper {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

// Converts one patient account into profile response payload.
    public ProfilPatientResponse toResponse(Patient patient) {
        String birthDate = patient.getBirthDate() == null ? null : patient.getBirthDate().format(DATE_FORMATTER);

        return ProfilPatientResponse.builder()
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


