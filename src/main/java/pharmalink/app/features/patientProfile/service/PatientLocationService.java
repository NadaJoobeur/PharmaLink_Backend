package pharmalink.app.features.patientProfile.service;

import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.patientProfile.dto.UpdatePatientLocationRequest;

// Definit la mise a jour de position du patient connecte.
public interface PatientLocationService {

    // Enregistre la position du patient connecte.
    MessageResponse updateLocation(String patientEmail, UpdatePatientLocationRequest request);
}
