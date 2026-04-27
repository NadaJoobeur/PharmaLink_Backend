package pharmalink.app.features.pharmacy.assistants.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.domain.comptes.model.AccountDisplayStatus;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;

import java.time.LocalDateTime;
import java.util.Set;

// DTO de sortie utilisé pour afficher les assistants côté pharmacien.
@Getter
@Builder
// Transporte les informations affichees sur un assistant cote frontend.
public class AssistantResponse {

    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private Long pharmacieId;
    private StatutUtilisateur statut;
    private AccountDisplayStatus displayStatus;
    private StatutAssistant statutAssistant;
    private Set<PermissionAssistant> permissions;
    private LocalDateTime dateInscription;
    private LocalDateTime dateDernierEnvoiInvitation;
    private LocalDateTime dateActivation;
}
