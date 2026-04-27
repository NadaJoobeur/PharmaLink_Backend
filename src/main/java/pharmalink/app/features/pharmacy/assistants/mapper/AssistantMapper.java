package pharmalink.app.features.pharmacy.assistants.mapper;

import java.util.LinkedHashSet;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantResponse;
import pharmalink.app.shared.accounts.AccountDisplayStatusResolver;

@Component
@RequiredArgsConstructor
// Transforme l'entite assistant en DTO de reponse pour le frontend.
public class AssistantMapper {

    private final AccountDisplayStatusResolver accountDisplayStatusResolver;

    // Convertit un assistant en réponse avec son statut affiché.
    public AssistantResponse toResponse(Assistant assistant) {
        return AssistantResponse.builder()
                .id(assistant.getId())
                .nom(assistant.getNom())
                .prenom(assistant.getPrenom())
                .email(assistant.getEmail())
                .telephone(assistant.getTelephone())
                .pharmacieId(assistant.getPharmacie().getId())
                .statut(assistant.getStatut())
                .displayStatus(accountDisplayStatusResolver.resolveUserStatus(assistant))
                .statutAssistant(assistant.getEffectiveStatutAssistant())
                .permissions(new LinkedHashSet<>(assistant.getPermissions()))
                .dateInscription(assistant.getDateInscription())
                .dateDernierEnvoiInvitation(assistant.getDateDernierEnvoiInvitation())
                .dateActivation(assistant.getDateActivation())
                .build();
    }
}
