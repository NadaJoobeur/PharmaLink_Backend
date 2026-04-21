package pharmalink.app.features.systemRules.service;

import pharmalink.app.features.systemRules.dto.SystemRulesRequest;
import pharmalink.app.features.systemRules.dto.SystemRulesResponse;

// Definit les cas d usage de la gestion admin des regles systeme.
public interface SystemRulesService {

    // Retourne la configuration systeme courante.
    SystemRulesResponse getCurrentRules(String currentAdminEmail);

    // Cree la configuration systeme initiale.
    SystemRulesResponse createRules(String currentAdminEmail, SystemRulesRequest request);

    // Met a jour une configuration systeme existante.
    SystemRulesResponse updateRules(String currentAdminEmail, Long rulesId, SystemRulesRequest request);
}
