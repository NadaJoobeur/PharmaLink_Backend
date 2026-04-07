package pharmalink.app.modules.pharmacie.service;

import pharmalink.app.modules.pharmacie.dto.PharmacieRegisterRequest;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;

public interface PharmacieService {

    PharmacieResponse register(PharmacieRegisterRequest request);
}
