package pharmalink.app.features.recherchepharmacies.service;

import java.util.List;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.features.recherchepharmacies.dto.ScanRecherchePharmaciesRequest;

// Cette interface declare la recherche pharmacies a partir du scan.
public interface ScanRecherchePharmaciesService {

    List<RecherchePharmaciesResponse> searchFromScan(ScanRecherchePharmaciesRequest request);
}