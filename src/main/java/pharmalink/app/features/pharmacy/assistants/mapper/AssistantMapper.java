package pharmalink.app.features.pharmacy.assistants.mapper;

import org.springframework.stereotype.Component;

import pharmalink.app.domain.accounts.model.Assistant;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantResponse;

import java.util.LinkedHashSet;

// Transforme l'entitÃ© Assistant en donnÃ©es simples pour le frontend pharmacien.
@Component
// Transforme l'entite assistant en DTO de reponse pour le frontend.
public class AssistantMapper {

    // Convertit un assistant en rÃ©ponse avec son statut mÃ©tier et ses dates de suivi.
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

