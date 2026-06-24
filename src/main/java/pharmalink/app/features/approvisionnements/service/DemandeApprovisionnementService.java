package pharmalink.app.features.approvisionnements.service;

import java.util.List;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.features.approvisionnements.dto.CreerDemandeApprovisionnementRequest;
import pharmalink.app.features.approvisionnements.dto.DemandeApprovisionnementResponse;
import pharmalink.app.features.approvisionnements.dto.TraiterDemandeApprovisionnementRequest;

// Declares the supply-request business operations.
public interface DemandeApprovisionnementService {

    DemandeApprovisionnementResponse creerDemande(CreerDemandeApprovisionnementRequest request);

    List<DemandeApprovisionnementResponse> getMesDemandes();

    void annulerDemande(Long id);

    List<DemandeApprovisionnementResponse> getDemandesPharmacien();

    DemandeApprovisionnementResponse traiterDemande(Long id, TraiterDemandeApprovisionnementRequest request);

    void supprimerDemande(Long id);

    ApprovisionnementOrdonnanceContent getOrdonnanceImage(Long id);

    int synchroniserDemandesDisponiblesDepuisStock(Long pharmacieId, Medicament medicament);
}