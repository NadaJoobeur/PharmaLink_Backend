package pharmalink.app.modules.assistant.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.modules.assistant.model.PermissionAssistant;
import pharmalink.app.modules.assistant.model.StatutAssistant;
import pharmalink.app.modules.auth.model.StatutUtilisateur;

import java.time.LocalDateTime;
import java.util.Set;

// DTO de sortie utilisé pour afficher les assistants côté pharmacien.
@Getter
@Builder
public class AssistantResponse {

    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private Long pharmacieId;
    private StatutUtilisateur statut;
    private StatutAssistant statutAssistant;
    private Set<PermissionAssistant> permissions;
    private LocalDateTime dateInscription;
    private LocalDateTime dateDernierEnvoiInvitation;
    private LocalDateTime dateActivation;
}
