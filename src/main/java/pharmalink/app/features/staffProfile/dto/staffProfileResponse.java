package pharmalink.app.features.staffProfile.dto;

import lombok.Builder;
import pharmalink.app.domain.accounts.model.Role;

// DTO de reponse contenant les informations personnelles du membre du staff connecte.
@Builder
public record staffProfileResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        String photoPath,
        Role role
) {
}
