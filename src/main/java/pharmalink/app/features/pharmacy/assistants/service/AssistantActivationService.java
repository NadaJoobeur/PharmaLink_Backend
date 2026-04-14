package pharmalink.app.features.pharmacy.assistants.service;

import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantSetPasswordRequest;

// Definit l'activation finale du compte assistant.
public interface AssistantActivationService {

// Active un assistant a partir de son token d'invitation.
    PharmacienActivationResponse activateAssistant(AssistantSetPasswordRequest request);
}

