package pharmalink.app.features.auth.mapper;

import org.springframework.stereotype.Component;

import pharmalink.app.domain.accounts.model.Assistant;
import pharmalink.app.domain.accounts.model.EmployePharmacie;
import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.CurrentUserResponse;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
// Transforme l utilisateur authentifie en payload de reponse pour le frontend.
public class AuthMapper {

    // Construit la reponse de login a partir de l utilisateur et du token genere.
    public AuthResponse toAuthResponse(Utilisateur utilisateur, String token) {
        return AuthResponse.builder()
                .token(token)
                .role(utilisateur.getRole().name())
                .nom(utilisateur.getNom())
                .prenom(utilisateur.getPrenom())
                .email(utilisateur.getEmail())
                .permissions(extractPermissions(utilisateur))
                .pharmacyId(extractPharmacyId(utilisateur))
                .pharmacyName(extractPharmacyName(utilisateur))
                .build();
    }

    // Construit la reponse de l utilisateur connecte pour le shell frontend.
    public CurrentUserResponse toCurrentUserResponse(Utilisateur utilisateur) {
        return CurrentUserResponse.builder()
                .role(utilisateur.getRole().name())
                .nom(utilisateur.getNom())
                .prenom(utilisateur.getPrenom())
                .email(utilisateur.getEmail())
                .photoPath(utilisateur.getPhotoPath())
                .permissions(extractPermissions(utilisateur))
                .pharmacyId(extractPharmacyId(utilisateur))
                .pharmacyName(extractPharmacyName(utilisateur))
                .build();
    }

    // Retourne les permissions si l utilisateur est un assistant.
    private Set<String> extractPermissions(Utilisateur utilisateur) {
        if (utilisateur instanceof Assistant assistant) {
            return assistant.getPermissions()
                    .stream()
                    .map(Enum::name)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }

        return Collections.emptySet();
    }

    // Retourne l identifiant de pharmacie si l utilisateur y est rattache.
    private Long extractPharmacyId(Utilisateur utilisateur) {
        Pharmacie pharmacie = extractPharmacy(utilisateur);
        return pharmacie == null ? null : pharmacie.getId();
    }

    // Retourne le nom de pharmacie si l utilisateur y est rattache.
    private String extractPharmacyName(Utilisateur utilisateur) {
        Pharmacie pharmacie = extractPharmacy(utilisateur);
        return pharmacie == null ? null : pharmacie.getNom();
    }

    // Retourne la pharmacie si l utilisateur est un employe de pharmacie.
    private Pharmacie extractPharmacy(Utilisateur utilisateur) {
        if (utilisateur instanceof EmployePharmacie employePharmacie) {
            return employePharmacie.getPharmacie();
        }

        return null;
    }
}
