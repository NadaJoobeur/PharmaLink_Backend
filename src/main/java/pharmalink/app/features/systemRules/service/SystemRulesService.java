package pharmalink.app.features.systemRules.service;

import pharmalink.app.features.systemRules.dto.SystemRulesRequest;
import pharmalink.app.features.systemRules.dto.SystemRulesResponse;

// Definit les cas d usage de la gestion admin des regles systeme.
public interface SystemRulesService {

    // Retourne la configuration systeme courante cote admin.
    SystemRulesResponse getCurrentRules(String currentAdminEmail);

    // Retourne la configuration systeme courante cote patient.
    SystemRulesResponse getCurrentRulesForPatient();

    // Cree la premiere configuration systeme.
    SystemRulesResponse createRules(String currentAdminEmail, SystemRulesRequest request);

    // Met a jour une configuration systeme existante.
    SystemRulesResponse updateRules(String currentAdminEmail, Long rulesId, SystemRulesRequest request);
}
