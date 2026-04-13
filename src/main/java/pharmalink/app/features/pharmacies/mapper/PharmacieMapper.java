package pharmalink.app.features.pharmacies.mapper;

import org.springframework.stereotype.Component;

import pharmalink.app.features.pharmacies.model.Pharmacie;
import pharmalink.app.features.pharmacies.model.StatutPharmacie;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieResponse;

import java.time.LocalDateTime;

// Ce fichier transforme l'entitÃ© pharmacie en rÃ©ponse API.
// Il calcule aussi si l'invitation d'activation est expirÃ©e pour Ã©viter ce calcul cÃ´tÃ© frontend.
@Component
// Transforme l'entite pharmacie en reponse exploitable par le frontend.
public class PharmacieMapper {

    // Cette mÃ©thode convertit une pharmacie en DTO de rÃ©ponse.
    // Elle renvoie les donnÃ©es utiles Ã  la liste admin et au modal de dÃ©tail.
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

    // Cette mÃ©thode calcule si l'invitation est expirÃ©e.
    // Une invitation est expirÃ©e si la pharmacie est encore APPROUVEE 24h aprÃ¨s l'envoi du lien.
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
