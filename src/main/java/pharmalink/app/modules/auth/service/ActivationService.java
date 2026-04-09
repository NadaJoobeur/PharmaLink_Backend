package pharmalink.app.modules.auth.service;

import pharmalink.app.modules.auth.dto.ActivationRequest;
import pharmalink.app.modules.auth.dto.ActivationResponse;

public interface ActivationService {

    // Cette méthode active le compte pharmacien à partir du token et du mot de passe choisi.
    ActivationResponse activatePharmacien(ActivationRequest request);
}
