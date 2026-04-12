package pharmalink.app.modules.assistant.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.modules.assistant.dto.AssistantResponse;
import pharmalink.app.modules.assistant.model.Assistant;

import java.util.LinkedHashSet;

// Transforme l'entité Assistant en données simples pour le frontend pharmacien.
@Component
public class AssistantMapper {

    // Convertit un assistant en réponse avec son statut métier et ses dates de suivi.
    public AssistantResponse toResponse(Assistant assistant) {
        return AssistantResponse.builder()
                .id(assistant.getId())
                .nom(assistant.getNom())
                .prenom(assistant.getPrenom())
                .email(assistant.getEmail())
                .telephone(assistant.getTelephone())
                .pharmacieId(assistant.getPharmacie().getId())
                .statut(assistant.getStatut())
                .statutAssistant(assistant.getEffectiveStatutAssistant())
                .permissions(new LinkedHashSet<>(assistant.getPermissions()))
                .dateInscription(assistant.getDateInscription())
                .dateDernierEnvoiInvitation(assistant.getDateDernierEnvoiInvitation())
                .dateActivation(assistant.getDateActivation())
                .build();
    }
}
