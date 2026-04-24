package pharmalink.app.domain.comptes.model;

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
import pharmalink.app.domain.pharmacies.model.Pharmacie;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

// EntitÃ© assistant rattachÃ©e Ã  une pharmacie avec suivi du statut d'invitation et d'activation.
@Entity
@Table(name = "assistants")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
// Represente un assistant rattache a une pharmacie et ses permissions.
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

    // Initialise un assistant avec ses donnÃ©es de base avant choix du statut final.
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

    // Met Ã  jour les informations visibles de l'assistant Ã  partir de la derniÃ¨re invitation.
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

    // Place l'assistant dans l'etat attente d'activation apres envoi ou renvoi du mail.
    public void markPendingActivation(String encodedTemporaryPassword, LocalDateTime sentAt) {
        this.setPassword(encodedTemporaryPassword);
        this.setStatut(StatutUtilisateur.INACTIF);
        this.setSuspendedByPharmacy(Boolean.FALSE);
        this.setStatutAvantSuspensionPharmacie(null);
        this.statutAssistant = StatutAssistant.EN_ATTENTE_ACTIVATION;
        this.dateDernierEnvoiInvitation = sentAt;
        this.dateActivation = null;
    }

    // Active definitivement l'assistant une fois son mot de passe confirme.
    public void markActive(String encodedPassword, LocalDateTime activatedAt) {
        this.setPassword(encodedPassword);
        this.setStatut(StatutUtilisateur.ACTIF);
        this.setSuspendedByPharmacy(Boolean.FALSE);
        this.setStatutAvantSuspensionPharmacie(null);
        this.statutAssistant = StatutAssistant.ACTIVE;
        this.dateActivation = activatedAt;
    }

    // Retourne un statut exploitable mÃªme pour les assistants dÃ©jÃ  prÃ©sents avant cette Ã©volution.
    public StatutAssistant getEffectiveStatutAssistant() {
        return this.statutAssistant == null ? StatutAssistant.ACTIVE : this.statutAssistant;
    }
}
