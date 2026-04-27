package pharmalink.app.features.auth.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.domain.comptes.model.AccountDisplayStatus;

import java.util.Set;

@Getter
@Builder
// Retourne les informations du compte connecte pour le shell frontend.
public class CurrentUserResponse {

    private String role;
    private String nom;
    private String prenom;
    private String email;
    private String photoPath;
    private Set<String> permissions;
    private Long pharmacyId;
    private String pharmacyName;
    private String onboardingRoute;
    private AccountDisplayStatus displayStatus;
}
