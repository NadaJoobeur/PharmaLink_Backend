package pharmalink.app.features.pharmacy.onboarding.service;

import java.util.List;

import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieResponse;

// Definit les operations admin de consultation et de decision sur les pharmacies.
public interface AdminPharmacieService {

    // Retourne toutes les pharmacies pour le tableau de bord admin.
    List<PharmacieResponse> getAllPharmacies();

    // Retourne le detail d'une pharmacie a partir de son identifiant.
    PharmacieResponse getPharmacyById(Long id);

    // Retourne le document justificatif demande pour une pharmacie donnee.
    PharmacieDocumentContent getPharmacyDocument(Long id, String type);

    // Valide une pharmacie en attente et prepare l'activation du proprietaire.
    PharmacieResponse validatePharmacy(Long id);

    // Refuse une pharmacie et enregistre le motif de refus.
    PharmacieResponse rejectPharmacy(Long id, String motif);

    // Met a jour le statut admin d une pharmacie deja operationnelle.
    PharmacieResponse updatePharmacyStatus(Long id, StatutPharmacie statut);
}
