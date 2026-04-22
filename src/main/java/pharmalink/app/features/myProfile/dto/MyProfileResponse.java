package pharmalink.app.features.myProfile.dto;

import lombok.Builder;
import pharmalink.app.domain.accounts.model.Role;

// Transporte les informations personnelles de l utilisateur connecte.
@Builder
public record MyProfileResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        String photoPath,
        Role role
) {
}
