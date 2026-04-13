package pharmalink.app.features.pharmacies.onboarding.service;

import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieRegisterRequest;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieResponse;

// Definit l'enregistrement initial d'une demande pharmacie.
public interface PharmacieService {

// Cree une nouvelle demande pharmacie a partir des donnees recues.
    PharmacieResponse register(PharmacieRegisterRequest request);
}
