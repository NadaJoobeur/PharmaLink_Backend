package pharmalink.app.modules.admin.service;

import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;

import java.util.List;

public interface AdminPharmacieService {

    List<PharmacieResponse> getAllPharmacies();

    PharmacieResponse getPharmacyById(Long id);

    PharmacieDocumentContent getPharmacyDocument(Long id, String type);

    PharmacieResponse validatePharmacy(Long id);
}
