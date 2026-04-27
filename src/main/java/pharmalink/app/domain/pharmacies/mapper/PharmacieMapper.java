package pharmalink.app.domain.pharmacies.mapper;

import java.time.LocalDateTime;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieResponse;
import pharmalink.app.shared.accounts.AccountDisplayStatusResolver;

@Component
@RequiredArgsConstructor
// Transforme l'entite pharmacie en reponse exploitable par le frontend.
public class PharmacieMapper {

    private final AccountDisplayStatusResolver accountDisplayStatusResolver;

    // Convertit une pharmacie en DTO de réponse.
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
                .ownerActivationStatus(accountDisplayStatusResolver.resolveOwnerActivationStatus(pharmacie))
                .dateEnvoiLienActivation(pharmacie.getDateEnvoiLienActivation())
                .invitationExpiree(isInvitationExpiree(pharmacie))
                .dateCreation(pharmacie.getDateCreation())
                .dateMiseAJour(pharmacie.getDateMiseAJour())
                .motifRefus(pharmacie.getMotifRefus())
                .build();
    }

    // Une invitation approuvée expire 24h après l'envoi.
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
