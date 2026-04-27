package pharmalink.app.shared.accounts;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.AccountDisplayStatus;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;

@Component
// Traduit les statuts internes en statuts affichables par le frontend.
public class AccountDisplayStatusResolver {

    // Retourne le statut affiche d'un utilisateur deja existant.
    public AccountDisplayStatus resolveUserStatus(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getStatut() == null) {
            return null;
        }

        if (utilisateur.getStatut() == StatutUtilisateur.SUSPENDED) {
            return AccountDisplayStatus.SUSPENDU;
        }

        if (utilisateur instanceof EmployePharmacie employePharmacie
                && employePharmacie.getPharmacie() != null
                && employePharmacie.getPharmacie().getStatut() == StatutPharmacie.SUSPENDUE) {
            return AccountDisplayStatus.SUSPENDU;
        }

        if (utilisateur instanceof Assistant assistant
                && assistant.getEffectiveStatutAssistant() == StatutAssistant.EN_ATTENTE_ACTIVATION) {
            return AccountDisplayStatus.EN_ATTENTE_ACTIVATION;
        }

        if (utilisateur.getStatut() == StatutUtilisateur.INACTIF) {
            return AccountDisplayStatus.EN_ATTENTE_ACTIVATION;
        }

        return AccountDisplayStatus.ACTIF;
    }

    // Retourne l'etat d'activation du futur pharmacien depuis la pharmacie.
    public AccountDisplayStatus resolveOwnerActivationStatus(Pharmacie pharmacie) {
        if (pharmacie == null || pharmacie.getStatut() == null) {
            return null;
        }

        return switch (pharmacie.getStatut()) {
            case EN_ATTENTE, REFUSEE -> null;
            case APPROUVEE -> AccountDisplayStatus.EN_ATTENTE_ACTIVATION;
            case ACTIVE -> AccountDisplayStatus.ACTIF;
            case SUSPENDUE -> AccountDisplayStatus.SUSPENDU;
        };
    }
}
