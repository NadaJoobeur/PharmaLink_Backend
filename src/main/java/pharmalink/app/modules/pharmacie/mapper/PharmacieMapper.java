package pharmalink.app.modules.pharmacie.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;
import pharmalink.app.modules.pharmacie.model.Pharmacie;

@Component
public class PharmacieMapper {

    public PharmacieResponse toResponse(Pharmacie pharmacie) {
        return PharmacieResponse.builder()
                .id(pharmacie.getId())

                // ── Informations pharmacie ────────────────────────────
                .nom(pharmacie.getNom())
                .telephone(pharmacie.getTelephone())
                .horaires(pharmacie.getHoraires())
                .estOuvert(pharmacie.getEstOuvert())
                .estValide(pharmacie.getEstValide())

                // ── Adresse ───────────────────────────────────────────
                .numeroBatiment(pharmacie.getNumeroBatiment())
                .rue(pharmacie.getRue())
                .ville(pharmacie.getVille())
                .codePostal(pharmacie.getCodePostal())
                .pays(pharmacie.getPays())

                // ── GPS ───────────────────────────────────────────────
                .latitude(pharmacie.getLatitude())
                .longitude(pharmacie.getLongitude())

                // ── Informations propriétaire ─────────────────────────
                .ownerNom(pharmacie.getOwnerNom())
                .ownerPrenom(pharmacie.getOwnerPrenom())
                .ownerEmail(pharmacie.getOwnerEmail())
                .ownerTelephone(pharmacie.getOwnerTelephone())

                // ── Workflow ──────────────────────────────────────────
                .statut(pharmacie.getStatut())
                .dateCreation(pharmacie.getDateCreation())
                .dateMiseAJour(pharmacie.getDateMiseAJour())
                .motifRefus(pharmacie.getMotifRefus())

                .build();
    }
}
