package pharmalink.app.features.pharmacies.team.service;

import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacies.team.dto.AssistantCreateRequest;
import pharmalink.app.features.pharmacies.team.dto.AssistantResponse;

import java.util.List;

// Definit la creation, la reinvitation et la consultation des assistants.
public interface AssistantService {

    // PrÃ©pare l'invitation assistant et envoie le mail d'activation.
    PharmacienActivationResponse createAssistant(AssistantCreateRequest request, String pharmacienEmail);

    // Retourne les assistants dÃ©jÃ  activÃ©s de la pharmacie du pharmacien connectÃ©.
    List<AssistantResponse> getAssistantsByPharmacien(String pharmacienEmail);
}
