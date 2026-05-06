package pharmalink.app.features.notifications.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;

@Service
// Resolves SSE channels from the authenticated user.
public class NotificationStreamAudienceResolver {

    // Retourne les canaux SSE visibles pour l utilisateur.
    public List<String> resolveChannels(Utilisateur user) {
        List<String> channels = new ArrayList<>();
        channels.add(userChannel(user.getId()));

        if (user.getRole() == Role.PATIENT && user instanceof Patient patient) {
            channels.add(patientChannel(patient.getId()));
            return channels;
        }

        if ((user.getRole() == Role.PHARMACIEN || user.getRole() == Role.ASSISTANT)
                && user instanceof EmployePharmacie employe
                && employe.getPharmacie() != null
                && employe.getPharmacie().getId() != null) {
            channels.add(pharmacyChannel(employe.getPharmacie().getId()));
            return channels;
        }

        if (user.getRole() == Role.ADMIN) {
            return channels;
        }

        throw new UnauthorizedException("Ce role n'est pas autorise a ouvrir le flux notifications.");
    }

    // Construit un canal cible utilisateur.
    public String userChannel(Long userId) {
        return "USER:" + userId;
    }

    // Construit un canal cible patient.
    public String patientChannel(Long patientId) {
        return "PATIENT:" + patientId;
    }

    // Construit un canal cible pharmacie.
    public String pharmacyChannel(Long pharmacyId) {
        return "PHARMACY:" + pharmacyId;
    }
}
