package pharmalink.app.features.systemRules.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.systemRules.model.RegleSysteme;
import pharmalink.app.features.systemRules.dto.SystemRulesRequest;
import pharmalink.app.features.systemRules.dto.SystemRulesResponse;

// Convertit les regles systeme entre entite JPA et DTO API.
@Component
public class SystemRulesMapper {

    // Construit la reponse API a partir de l entite persistee.
    public SystemRulesResponse toResponse(RegleSysteme regleSysteme) {
        return new SystemRulesResponse(
                regleSysteme.getId(),
                regleSysteme.getMinRayonKm(),
                regleSysteme.getMaxRayonKm(),
                regleSysteme.getLimiteResultatsPharmacies()
        );
    }

    // Recopie les valeurs de la requete sur l entite cible.
    public void updateEntityFromRequest(SystemRulesRequest request, RegleSysteme regleSysteme) {
        regleSysteme.setMinRayonKm(request.minRayonKm());
        regleSysteme.setMaxRayonKm(request.maxRayonKm());
        regleSysteme.setLimiteResultatsPharmacies(request.limiteResultatsPharmacies());
    }
}
