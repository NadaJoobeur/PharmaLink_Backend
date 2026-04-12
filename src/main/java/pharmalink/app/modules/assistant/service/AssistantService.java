package pharmalink.app.modules.assistant.service;

import pharmalink.app.modules.assistant.dto.AssistantCreateRequest;
import pharmalink.app.modules.assistant.dto.AssistantResponse;
import pharmalink.app.modules.auth.dto.ActivationResponse;

import java.util.List;

public interface AssistantService {

    // Prépare l'invitation assistant et envoie le mail d'activation.
    ActivationResponse createAssistant(AssistantCreateRequest request, String pharmacienEmail);

    // Retourne les assistants déjà activés de la pharmacie du pharmacien connecté.
    List<AssistantResponse> getAssistantsByPharmacien(String pharmacienEmail);
}
