package pharmalink.app.features.patientProfile.mapper;

import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.features.patientProfile.dto.PatientProfileResponse;

@Component
// Transforme l'entité patient en réponse profil.
public class PatientProfileMapper {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    // Construit la réponse profil complète.
    public PatientProfileResponse toResponse(Patient patient) {
        String birthDate = patient.getBirthDate() == null ? null : patient.getBirthDate().format(DATE_FORMATTER);
        AddressParts addressParts = splitAddress(patient.getAddress());

        return PatientProfileResponse.builder()
                .firstName(patient.getPrenom())
                .lastName(patient.getNom())
                .email(patient.getEmail())
                .phone(patient.getTelephone())
                .birthDate(birthDate)
                .buildingNumber(addressParts.buildingNumber())
                .street(addressParts.street())
                .address(patient.getAddress())
                .city(patient.getCity())
                .postalCode(patient.getPostalCode())
                .latitude(patient.getLatitude())
                .longitude(patient.getLongitude())
                .build();
    }

    // Découpe l'adresse stockée.
    private AddressParts splitAddress(String address) {
        String trimmed = address == null ? "" : address.trim();

        if (trimmed.isBlank()) {
            return new AddressParts("", "");
        }

        String[] parts = trimmed.split("\\s+", 2);
        if (parts.length < 2 || !looksLikeBuildingNumber(parts[0])) {
            return new AddressParts("", trimmed);
        }

        return new AddressParts(parts[0], parts[1].trim());
    }

    // Détecte un numéro de bâtiment plausible.
    private boolean looksLikeBuildingNumber(String value) {
        return value.matches(".*\\d.*");
    }

    // Transporte les morceaux d'adresse.
    private record AddressParts(String buildingNumber, String street) {
    }
}
