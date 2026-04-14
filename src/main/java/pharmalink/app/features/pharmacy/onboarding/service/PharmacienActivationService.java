package pharmalink.app.features.pharmacy.onboarding.service;

import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationRequest;

// Definit l'activation finale du compte pharmacien proprietaire.
public interface PharmacienActivationService {

    // Cette mÃ©thode active le compte pharmacien Ã  partir du token et du mot de passe choisi.
    PharmacienActivationResponse activatePharmacien(PharmacienActivationRequest request);
}

