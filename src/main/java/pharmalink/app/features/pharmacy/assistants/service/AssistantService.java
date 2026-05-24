package pharmalink.app.features.pharmacy.assistants.service;

import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantCreateRequest;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantResponse;
import pharmalink.app.features.pharmacy.assistants.dto.UpdateAssistantRequest;
import pharmalink.app.features.pharmacy.assistants.dto.UpdateAssistantStatusRequest;
import pharmalink.app.features.auth.dto.MessageResponse;

import java.util.List;

// Definit la creation, la reinvitation et la consultation des assistants.
public interface AssistantService {

    // Prepare l'invitation assistant et envoie le mail d'activation.
    PharmacienActivationResponse createAssistant(AssistantCreateRequest request, String pharmacienEmail);

    // Retourne les assistants rattaches a la pharmacie du pharmacien connecte.
    List<AssistantResponse> getAssistantsByPharmacien(String pharmacienEmail);

    // Met a jour les informations metier d un assistant pour la pharmacie courante.
    AssistantResponse updateAssistant(Long assistantId, UpdateAssistantRequest request, String pharmacienEmail);

    // Supprime un assistant de la pharmacie courante et nettoie ses donnees techniques.
    MessageResponse deleteAssistant(Long assistantId, String pharmacienEmail);

    // Met a jour le statut d'un assistant deja active pour la pharmacie courante.
    AssistantResponse updateAssistantStatus(Long assistantId, UpdateAssistantStatusRequest request, String pharmacienEmail);
}
