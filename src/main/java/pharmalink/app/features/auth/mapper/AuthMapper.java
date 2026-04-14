package pharmalink.app.features.auth.mapper;

import org.springframework.stereotype.Component;

import pharmalink.app.domain.accounts.model.Assistant;
import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.features.auth.dto.AuthResponse;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
// Transforme l'utilisateur authentifie en payload de reponse pour le frontend.
public class AuthMapper {

// Construit la reponse de login a partir de l'utilisateur et du token genere.
    public AuthResponse toAuthResponse(Utilisateur utilisateur, String token) {
        Set<String> permissions = Collections.emptySet();

        // Si l'utilisateur est un assistant, on renvoie aussi ses permissions.
        if (utilisateur instanceof Assistant assistant) {
            permissions = assistant.getPermissions()
                    .stream()
                    .map(Enum::name)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }

        return AuthResponse.builder()
                .token(token)
                .role(utilisateur.getRole().name())
                .nom(utilisateur.getNom())
                .prenom(utilisateur.getPrenom())
                .email(utilisateur.getEmail())
                .permissions(permissions)
                .build();
    }
}
