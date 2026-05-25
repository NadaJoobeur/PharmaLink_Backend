package pharmalink.app.features.auth.mapper;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.CurrentUserResponse;
import pharmalink.app.shared.accounts.AccountDisplayStatusResolver;

@Component
@RequiredArgsConstructor
// Transforme l utilisateur authentifie en payload de reponse pour le frontend.
public class AuthMapper {

    private final AccountDisplayStatusResolver accountDisplayStatusResolver;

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
                .onboardingRoute(extractOnboardingRoute(utilisateur))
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
                .onboardingRoute(extractOnboardingRoute(utilisateur))
                .displayStatus(accountDisplayStatusResolver.resolveUserStatus(utilisateur))
                .build();
    }

    private Set<String> extractPermissions(Utilisateur utilisateur) {
        if (utilisateur instanceof Assistant assistant) {
            return assistant.getPermissions()
                    .stream()
                    .map(Enum::name)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }

        return Collections.emptySet();
    }

    private Long extractPharmacyId(Utilisateur utilisateur) {
        Pharmacie pharmacie = extractPharmacy(utilisateur);
        return pharmacie == null ? null : pharmacie.getId();
    }

    private String extractPharmacyName(Utilisateur utilisateur) {
        Pharmacie pharmacie = extractPharmacy(utilisateur);
        return pharmacie == null ? null : pharmacie.getNom();
    }

    private String extractOnboardingRoute(Utilisateur utilisateur) {
        if (utilisateur instanceof Patient patient) {
            if (patient.getLatitude() == null || patient.getLongitude() == null) {
                return "/patient/onboarding/location";
            }
        }

        if (utilisateur instanceof Pharmacien pharmacien) {
            Pharmacie pharmacie = pharmacien.getPharmacie();

            if (pharmacie == null || isPharmacyProfileIncomplete(pharmacie)) {
                return "/pharmacy/onboarding";
            }

            if (Boolean.TRUE.equals(pharmacien.getPasswordChangeRequired())) {
                return "/pharmacy/staff-profile";
            }
        }

        return null;
    }

    private Pharmacie extractPharmacy(Utilisateur utilisateur) {
        if (utilisateur instanceof EmployePharmacie employePharmacie) {
            return employePharmacie.getPharmacie();
        }

        return null;
    }

    private boolean isPharmacyProfileIncomplete(Pharmacie pharmacie) {
        return isBlank(pharmacie.getHoraires())
                || isBlank(pharmacie.getNumeroBatiment())
                || isBlank(pharmacie.getRue())
                || isBlank(pharmacie.getVille())
                || pharmacie.getCodePostal() == null
                || isBlank(pharmacie.getPays())
                || pharmacie.getLatitude() == null
                || pharmacie.getLongitude() == null
                || isBlank(pharmacie.getCheminCnopt())
                || isBlank(pharmacie.getCheminAutorisation());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
