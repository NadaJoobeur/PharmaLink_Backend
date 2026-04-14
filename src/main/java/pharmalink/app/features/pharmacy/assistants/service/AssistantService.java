package pharmalink.app.features.pharmacy.assistants.service;

import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantCreateRequest;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantResponse;

import java.util.List;

// Definit la creation, la reinvitation et la consultation des assistants.
public interface AssistantService {

    // PrÃ©pare l'invitation assistant et envoie le mail d'activation.
    PharmacienActivationResponse createAssistant(AssistantCreateRequest request, String pharmacienEmail);

    // Retourne les assistants dÃ©jÃ  activÃ©s de la pharmacie du pharmacien connectÃ©.
    List<AssistantResponse> getAssistantsByPharmacien(String pharmacienEmail);
}

