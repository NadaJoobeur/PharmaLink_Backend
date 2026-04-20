package pharmalink.app.features.patientProfile.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.accounts.model.Patient;
import pharmalink.app.domain.accounts.repository.PatientRepository;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.patientProfile.dto.UpdatePatientLocationRequest;

@Service
@RequiredArgsConstructor
@Transactional
// Implemente la mise a jour de position du patient connecte.
public class PatientLocationServiceImpl implements PatientLocationService {

    private final PatientRepository patientRepository;

    @Override
    // Enregistre la nouvelle position du patient puis confirme l operation.
    public MessageResponse updateLocation(String patientEmail, UpdatePatientLocationRequest request) {
        Patient patient = patientRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Patient introuvable"));

        patient.setLatitude(request.getLatitude());
        patient.setLongitude(request.getLongitude());

        patientRepository.save(patient);

        return new MessageResponse("Position enregistree avec succes");
    }
}
