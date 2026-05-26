package pharmalink.app.features.pharmacy.assistants.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;

import java.util.Set;

@Getter
@Setter
// Transporte les donnees metier modifiables d un assistant par son pharmacien.
public class UpdateAssistantRequest {

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank(message = "Le prenom est obligatoire")
    private String prenom;

    @NotBlank(message = "Le telephone est obligatoire")
    private String telephone;

    @NotEmpty(message = "Au moins une permission doit etre selectionnee")
    private Set<PermissionAssistant> permissions;

    // Le statut reste optionnel pour permettre l edition des assistants en attente d activation.
    private StatutUtilisateur statut;
}
