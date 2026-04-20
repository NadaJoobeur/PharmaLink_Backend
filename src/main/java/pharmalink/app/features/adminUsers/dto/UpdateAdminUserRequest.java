package pharmalink.app.features.adminUsers.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pharmalink.app.domain.accounts.model.PermissionAssistant;
import pharmalink.app.domain.accounts.model.StatutUtilisateur;

import java.util.Set;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Transporte les donnees modifiables depuis la page admin de mise a jour utilisateur.
public class UpdateAdminUserRequest {

    @NotBlank
    private String prenom;

    @NotBlank
    private String nom;

    @NotBlank
    @Email
    private String email;

    private String telephone;

    @NotNull
    private StatutUtilisateur statut;

    private Double latitude;

    private Double longitude;

    private Set<PermissionAssistant> permissions;
}
