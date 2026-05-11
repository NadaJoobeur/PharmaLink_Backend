package pharmalink.app.features.adminUsers.mapper;

import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Admin;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.adminUsers.dto.AdminUserDetailResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserPharmacyOptionResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserSummaryResponse;
import pharmalink.app.shared.accounts.AccountDisplayStatusResolver;

@Component
@RequiredArgsConstructor
// Convertit les entites utilisateur en DTOs admin de lecture.
public class AdminUsersMapper {

    private final AccountDisplayStatusResolver accountDisplayStatusResolver;

    public AdminUserSummaryResponse toSummary(Utilisateur utilisateur) {
        Pharmacie pharmacie = extractPharmacy(utilisateur);

        return AdminUserSummaryResponse.builder()
                .id(utilisateur.getId())
                .prenom(utilisateur.getPrenom())
                .nom(utilisateur.getNom())
                .email(utilisateur.getEmail())
                .telephone(utilisateur.getTelephone())
                .role(utilisateur.getRole())
                .statut(utilisateur.getStatut())
                .displayStatus(accountDisplayStatusResolver.resolveUserStatus(utilisateur))
                .statutAssistant(extractAssistantStatus(utilisateur))
                .dateInscription(utilisateur.getDateInscription())
                .createdByAdmin(utilisateur.getCreatedByAdmin())
                .photoPath(utilisateur.getPhotoPath())
                .pharmacieId(pharmacie == null ? null : pharmacie.getId())
                .pharmacieName(pharmacie == null ? null : pharmacie.getNom())
                .build();
    }

    public AdminUserDetailResponse toDetail(Utilisateur utilisateur, Pharmacien linkedPharmacien) {
        Pharmacie pharmacie = extractPharmacy(utilisateur);

        return AdminUserDetailResponse.builder()
                .id(utilisateur.getId())
                .prenom(utilisateur.getPrenom())
                .nom(utilisateur.getNom())
                .email(utilisateur.getEmail())
                .telephone(utilisateur.getTelephone())
                .photoPath(utilisateur.getPhotoPath())
                .role(utilisateur.getRole())
                .statut(utilisateur.getStatut())
                .displayStatus(accountDisplayStatusResolver.resolveUserStatus(utilisateur))
                .createdByAdmin(utilisateur.getCreatedByAdmin())
                .dateInscription(utilisateur.getDateInscription())
                .latitude(extractLatitude(utilisateur))
                .longitude(extractLongitude(utilisateur))
                .totpConfigured(extractTotpConfigured(utilisateur))
                .pharmacieId(pharmacie == null ? null : pharmacie.getId())
                .pharmacieName(pharmacie == null ? null : pharmacie.getNom())
                .pharmacienId(extractPharmacienId(utilisateur, linkedPharmacien))
                .pharmacienNomComplet(extractPharmacienFullName(utilisateur, linkedPharmacien, pharmacie))
                .permissions(extractPermissions(utilisateur))
                .statutAssistant(extractAssistantStatus(utilisateur))
                .dateDernierEnvoiInvitation(extractLastInvitationDate(utilisateur))
                .dateActivation(extractActivationDate(utilisateur))
                .roleOriginel(utilisateur.getRoleOriginel())
                .dateFinRoleTemporaire(utilisateur.getDateFinRoleTemporaire())
                .roleTemporaireActif(Boolean.TRUE.equals(utilisateur.getRoleTemporaireActif()))
                .build();
    }

    public AdminUserPharmacyOptionResponse toPharmacyOption(Pharmacie pharmacie, Pharmacien activePharmacien) {
        return AdminUserPharmacyOptionResponse.builder()
                .id(pharmacie.getId())
                .name(pharmacie.getNom())
                .city(pharmacie.getVille())
                .status(pharmacie.getStatut())
                .activePharmacienId(activePharmacien == null ? null : activePharmacien.getId())
                .activePharmacienFullName(
                        activePharmacien == null
                                ? null
                                : buildFullName(activePharmacien.getPrenom(), activePharmacien.getNom())
                )
                .build();
    }

    private Pharmacie extractPharmacy(Utilisateur utilisateur) {
        if (utilisateur instanceof EmployePharmacie employePharmacie) {
            return employePharmacie.getPharmacie();
        }
        return null;
    }

    private StatutAssistant extractAssistantStatus(Utilisateur utilisateur) {
        if (utilisateur instanceof Assistant assistant) {
            return assistant.getEffectiveStatutAssistant();
        }
        return null;
    }

    private Set<PermissionAssistant> extractPermissions(Utilisateur utilisateur) {
        if (utilisateur instanceof Assistant assistant) {
            return assistant.getPermissions();
        }
        return null;
    }

    private Double extractLatitude(Utilisateur utilisateur) {
        if (utilisateur instanceof Patient patient) {
            return patient.getLatitude();
        }
        return null;
    }

    private Double extractLongitude(Utilisateur utilisateur) {
        if (utilisateur instanceof Patient patient) {
            return patient.getLongitude();
        }
        return null;
    }

    private Boolean extractTotpConfigured(Utilisateur utilisateur) {
        if (utilisateur instanceof Admin admin) {
            return admin.getTotpSecret() != null && !admin.getTotpSecret().isBlank();
        }
        return null;
    }

    private java.time.LocalDateTime extractLastInvitationDate(Utilisateur utilisateur) {
        if (utilisateur instanceof Assistant assistant) {
            return assistant.getDateDernierEnvoiInvitation();
        }
        return null;
    }

    private java.time.LocalDateTime extractActivationDate(Utilisateur utilisateur) {
        if (utilisateur instanceof Assistant assistant) {
            return assistant.getDateActivation();
        }
        return null;
    }

    private Long extractPharmacienId(Utilisateur utilisateur, Pharmacien linkedPharmacien) {
        if (utilisateur instanceof Pharmacien pharmacien) {
            return pharmacien.getId();
        }
        return linkedPharmacien == null ? null : linkedPharmacien.getId();
    }

    private String extractPharmacienFullName(Utilisateur utilisateur, Pharmacien linkedPharmacien, Pharmacie pharmacie) {
        if (utilisateur instanceof Pharmacien pharmacien) {
            return buildFullName(pharmacien.getPrenom(), pharmacien.getNom());
        }

        if (linkedPharmacien != null) {
            return buildFullName(linkedPharmacien.getPrenom(), linkedPharmacien.getNom());
        }

        if (utilisateur instanceof Assistant && pharmacie != null) {
            return buildFullName(pharmacie.getOwnerPrenom(), pharmacie.getOwnerNom());
        }

        return null;
    }

    private String buildFullName(String prenom, String nom) {
        String left = prenom == null ? "" : prenom.trim();
        String right = nom == null ? "" : nom.trim();
        String fullName = (left + " " + right).trim();
        return fullName.isEmpty() ? null : fullName;
    }
}
