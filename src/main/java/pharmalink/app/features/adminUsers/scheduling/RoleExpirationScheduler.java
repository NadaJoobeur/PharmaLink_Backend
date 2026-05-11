package pharmalink.app.features.adminUsers.scheduling;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.features.adminUsers.dto.RoleChangeRequest;
import pharmalink.app.features.adminUsers.service.RoleChangeService;

import java.time.LocalDateTime;
import java.util.List;

// Detecte et revoque automatiquement les roles temporaires expires toutes les 5 minutes.
@Component
@RequiredArgsConstructor
@Slf4j
public class RoleExpirationScheduler {

    private final UtilisateurRepository utilisateurRepository;
    private final RoleChangeService roleChangeService;

    // Email systeme utilise comme initiateur des revocations automatiques.
    private static final String SYSTEM_EMAIL = "system@pharmalink.internal";

    @Scheduled(fixedDelay = 300000)
    // Parcourt les roles temporaires expires et restaure le role originel de chaque utilisateur concerne.
    public void revoquerRolesTemporairesExpires() {
        List<Utilisateur> utilisateursExpires = utilisateurRepository
                .findAllByRoleTemporaireActifTrueAndDateFinRoleTemporaireIsLessThanEqual(LocalDateTime.now());

        if (utilisateursExpires.isEmpty()) {
            return;
        }

        log.info("[RoleExpirationScheduler] {} role(s) temporaire(s) expire(s) a traiter.", utilisateursExpires.size());

        for (Utilisateur utilisateur : utilisateursExpires) {
            try {
                traiterRevocation(utilisateur);
            } catch (Exception e) {
                // Un echec individuel ne bloque pas le traitement des utilisateurs suivants.
                log.error("[RoleExpirationScheduler] Echec de revocation pour l utilisateur id={} : {}",
                        utilisateur.getId(), e.getMessage());
            }
        }
    }

    // Construit la requete de retour au role originel et declenche la transition.
    private void traiterRevocation(Utilisateur utilisateur) {
        Role roleOriginel = utilisateur.getRoleOriginel();

        if (roleOriginel == null) {
            log.warn("[RoleExpirationScheduler] Utilisateur id={} marque temporaire mais sans roleOriginel — ignore.",
                    utilisateur.getId());
            return;
        }

        RoleChangeRequest request = new RoleChangeRequest();
        request.setNouveauRole(roleOriginel);
        request.setDefinitif(true);

        // Restaurer la pharmacie d origine si le role cible est un role employe.
        if (utilisateur.getPharmacieOriginalId() != null) {
            request.setPharmacieId(utilisateur.getPharmacieOriginalId());
        }

        // Le scheduler utilise un email systeme fictif : findByIdAndEmailNot ne l exclura pas.
        roleChangeService.changeRole(SYSTEM_EMAIL, utilisateur.getId(), request);

        log.info("[RoleExpirationScheduler] Utilisateur id={} revoque de {} vers {}.",
                utilisateur.getId(), utilisateur.getRole(), roleOriginel);
    }
}
