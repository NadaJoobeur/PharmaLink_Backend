package pharmalink.app.modules.assistant.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.modules.auth.model.EmployePharmacie;
import pharmalink.app.modules.auth.model.Role;
import pharmalink.app.modules.auth.model.StatutUtilisateur;
import pharmalink.app.modules.pharmacie.model.Pharmacie;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

// Entité assistant rattachée à une pharmacie avec suivi du statut d'invitation et d'activation.
@Entity
@Table(name = "assistants")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
public class Assistant extends EmployePharmacie {

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_assistant", length = 40)
    private StatutAssistant statutAssistant;

    @Column(name = "date_dernier_envoi_invitation")
    private LocalDateTime dateDernierEnvoiInvitation;

    @Column(name = "date_activation")
    private LocalDateTime dateActivation;

    @Convert(converter = PermissionAssistantConverter.class)
    @Column(name = "permissions", nullable = false, length = 255)
    private Set<PermissionAssistant> permissions = EnumSet.noneOf(PermissionAssistant.class);

    // Initialise un assistant avec ses données de base avant choix du statut final.
    public Assistant(String email,
                     String nom,
                     String prenom,
                     String telephone,
                     Pharmacie pharmacie,
                     Set<PermissionAssistant> permissions) {
        this.setEmail(email);
        this.setRole(Role.ASSISTANT);
        this.setCreatedByAdmin(false);
        this.setPharmacie(pharmacie);
        this.refreshInvitationData(nom, prenom, telephone, permissions);
    }

    // Met à jour les informations visibles de l'assistant à partir de la dernière invitation.
    public void refreshInvitationData(String nom,
                                      String prenom,
                                      String telephone,
                                      Set<PermissionAssistant> permissions) {
        this.setNom(nom);
        this.setPrenom(prenom);
        this.setTelephone(telephone);
        this.permissions = (permissions == null || permissions.isEmpty())
                ? EnumSet.noneOf(PermissionAssistant.class)
                : EnumSet.copyOf(permissions);
    }

    // Place l'assistant dans l'état attente d'activation après envoi ou renvoi du mail.
    public void markPendingActivation(String encodedTemporaryPassword, LocalDateTime sentAt) {
        this.setPassword(encodedTemporaryPassword);
        this.setStatut(StatutUtilisateur.INACTIF);
        this.statutAssistant = StatutAssistant.EN_ATTENTE_ACTIVATION;
        this.dateDernierEnvoiInvitation = sentAt;
        this.dateActivation = null;
    }

    // Active définitivement l'assistant une fois son mot de passe confirmé.
    public void markActive(String encodedPassword, LocalDateTime activatedAt) {
        this.setPassword(encodedPassword);
        this.setStatut(StatutUtilisateur.ACTIF);
        this.statutAssistant = StatutAssistant.ACTIVE;
        this.dateActivation = activatedAt;
    }

    // Retourne un statut exploitable même pour les assistants déjà présents avant cette évolution.
    public StatutAssistant getEffectiveStatutAssistant() {
        return this.statutAssistant == null ? StatutAssistant.ACTIVE : this.statutAssistant;
    }
}
