package pharmalink.app.features.pharmacies.team.service;

import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacies.team.dto.AssistantSetPasswordRequest;

// Definit l'activation finale du compte assistant.
public interface AssistantActivationService {

// Active un assistant a partir de son token d'invitation.
    PharmacienActivationResponse activateAssistant(AssistantSetPasswordRequest request);
}
