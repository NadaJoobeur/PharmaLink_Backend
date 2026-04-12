package pharmalink.app.modules.auth.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.modules.assistant.model.Assistant;
import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.model.Utilisateur;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AuthMapper {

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
