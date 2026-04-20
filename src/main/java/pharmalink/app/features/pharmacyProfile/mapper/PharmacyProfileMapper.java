package pharmalink.app.features.pharmacyProfile.mapper;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.pharmacyProfile.dto.PharmacyProfileResponse;
import pharmalink.app.features.pharmacyProfile.dto.UpdatePharmacyProfileRequest;

@Component
// Transforme l entite Pharmacie pour la feature pharmacyProfile.
public class PharmacyProfileMapper {

    // Convertit une pharmacie en reponse pour la page Ma pharmacie.
    public PharmacyProfileResponse toResponse(Pharmacie pharmacie) {
        return PharmacyProfileResponse.builder()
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
                .cnoptUploaded(StringUtils.hasText(pharmacie.getCheminCnopt()))
                .autorisationUploaded(StringUtils.hasText(pharmacie.getCheminAutorisation()))
                .dateMiseAJour(pharmacie.getDateMiseAJour())
                .build();
    }

    // Applique les champs modifiables de la requete sur l entite pharmacie.
    public void updateEntity(Pharmacie pharmacie, UpdatePharmacyProfileRequest request) {
        pharmacie.setNom(request.getNom().trim());
        pharmacie.setTelephone(request.getTelephone().trim());
        pharmacie.setHoraires(request.getHoraires().trim());
        pharmacie.setNumeroBatiment(request.getNumeroBatiment().trim());
        pharmacie.setRue(request.getRue().trim());
        pharmacie.setVille(request.getVille().trim());
        pharmacie.setCodePostal(request.getCodePostal());
        pharmacie.setPays(request.getPays().trim());
        pharmacie.setLatitude(request.getLatitude());
        pharmacie.setLongitude(request.getLongitude());
    }
}
