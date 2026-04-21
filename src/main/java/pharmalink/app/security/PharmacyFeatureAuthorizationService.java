package pharmalink.app.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import pharmalink.app.domain.accounts.model.Assistant;
import pharmalink.app.domain.accounts.model.PermissionAssistant;
import pharmalink.app.domain.accounts.model.Pharmacien;
import pharmalink.app.domain.accounts.repository.AdminRepository;
import pharmalink.app.domain.accounts.repository.AssistantRepository;
import pharmalink.app.domain.accounts.repository.PharmacienRepository;

// Service d autorisation metier verifiant l acces a une pharmacie et a ses features.
@Service
@RequiredArgsConstructor
public class PharmacyFeatureAuthorizationService {

    private final PharmacienRepository pharmacienRepository;
    private final AssistantRepository assistantRepository;
    private final AdminRepository adminRepository;

    // Autorise l acces a une pharmacie pour son pharmacien ou un assistant de cette pharmacie.
    public boolean canAccessPharmacy(Authentication authentication, Long pharmacieId) {
        if (authentication == null || !authentication.isAuthenticated() || pharmacieId == null) {
            return false;
        }

        String email = authentication.getName();

        return pharmacienRepository.findByEmail(email)
                .map(pharmacien -> belongsToPharmacy(pharmacien, pharmacieId))
                .orElseGet(() -> assistantRepository.findByEmail(email)
                        .map(assistant -> belongsToPharmacy(assistant, pharmacieId))
                        .orElse(false));
    }

    // Autorise l acces a une feature de pharmacie selon la permission demandee pour un assistant.
    public boolean canAccessFeature(
            Authentication authentication,
            Long pharmacieId,
            PermissionAssistant permission
    ) {
        if (authentication == null || !authentication.isAuthenticated() || pharmacieId == null) {
            return false;
        }

        String email = authentication.getName();

        return pharmacienRepository.findByEmail(email)
                .map(pharmacien -> belongsToPharmacy(pharmacien, pharmacieId))
                .orElseGet(() -> assistantRepository.findByEmail(email)
                        .map(assistant -> belongsToPharmacy(assistant, pharmacieId)
                                && assistant.getPermissions().contains(permission))
                        .orElse(false));
    }

    // Autorise la creation et la modification de stock a l admin ou aux acteurs stock de la pharmacie.
    public boolean canManageStock(Authentication authentication, Long pharmacieId) {
        if (authentication == null || !authentication.isAuthenticated() || pharmacieId == null) {
            return false;
        }

        String email = authentication.getName();

        if (adminRepository.findByEmail(email).isPresent()) {
            return true;
        }

        return canAccessFeature(authentication, pharmacieId, PermissionAssistant.STOCK);
    }

    // Verifie que le pharmacien connecte appartient a la pharmacie cible.
    private boolean belongsToPharmacy(Pharmacien pharmacien, Long pharmacieId) {
        return pharmacien.getPharmacie() != null
                && pharmacieId.equals(pharmacien.getPharmacie().getId());
    }

    // Verifie que l assistant connecte appartient a la pharmacie cible.
    private boolean belongsToPharmacy(Assistant assistant, Long pharmacieId) {
        return assistant.getPharmacie() != null
                && pharmacieId.equals(assistant.getPharmacie().getId());
    }
}
