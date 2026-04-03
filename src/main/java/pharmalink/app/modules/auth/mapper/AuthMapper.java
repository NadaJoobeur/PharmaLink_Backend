package pharmalink.app.modules.auth.mapper;

import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.model.Utilisateur;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    // Utilisateur (entité) → AuthResponse (DTO)
    public AuthResponse toAuthResponse(Utilisateur utilisateur, String token) {
        return AuthResponse.builder()
                .token(token)
                .role(utilisateur.getRole().name())
                .nom(utilisateur.getNom())
                .prenom(utilisateur.getPrenom())
                .email(utilisateur.getEmail())
                .build();
    }
}