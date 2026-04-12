package pharmalink.app.modules.pharmacie.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;
import pharmalink.app.modules.pharmacie.model.Pharmacie;
import pharmalink.app.modules.pharmacie.model.StatutPharmacie;

import java.time.LocalDateTime;

// Ce fichier transforme l'entité pharmacie en réponse API.
// Il calcule aussi si l'invitation d'activation est expirée pour éviter ce calcul côté frontend.
@Component
public class PharmacieMapper {

    // Cette méthode convertit une pharmacie en DTO de réponse.
    // Elle renvoie les données utiles à la liste admin et au modal de détail.
    public PharmacieResponse toResponse(Pharmacie pharmacie) {
        return PharmacieResponse.builder()
                .id(pharmacie.getId())
                .nom(pharmacie.getNom())
                .telephone(pharmacie.getTelephone())
                .horaires(pharmacie.getHoraires())
                .estOuvert(pharmacie.getEstOuvert())
                .numeroBatiment(pharmacie.getNumeroBatiment())
                .rue(pharmacie.getRue())
                .ville(pharmacie.getVille())
                .codePostal(pharmacie.getCodePostal())
                .pays(pharmacie.getPays())
                .latitude(pharmacie.getLatitude())
                .longitude(pharmacie.getLongitude())
                .ownerNom(pharmacie.getOwnerNom())
                .ownerPrenom(pharmacie.getOwnerPrenom())
                .ownerEmail(pharmacie.getOwnerEmail())
                .ownerTelephone(pharmacie.getOwnerTelephone())
                .statut(pharmacie.getStatut())
                .dateEnvoiLienActivation(pharmacie.getDateEnvoiLienActivation())
                .invitationExpiree(isInvitationExpiree(pharmacie))
                .dateCreation(pharmacie.getDateCreation())
                .dateMiseAJour(pharmacie.getDateMiseAJour())
                .motifRefus(pharmacie.getMotifRefus())
                .build();
    }

    // Cette méthode calcule si l'invitation est expirée.
    // Une invitation est expirée si la pharmacie est encore APPROUVEE 24h après l'envoi du lien.
    private boolean isInvitationExpiree(Pharmacie pharmacie) {
        if (pharmacie.getStatut() != StatutPharmacie.APPROUVEE) {
            return false;
        }

        if (pharmacie.getDateEnvoiLienActivation() == null) {
            return false;
        }

        return LocalDateTime.now().isAfter(
                pharmacie.getDateEnvoiLienActivation().plusHours(24)
        );
    }
}
