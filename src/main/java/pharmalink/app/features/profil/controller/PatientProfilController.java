package pharmalink.app.features.profil.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.profil.dto.MettreAJourPositionPatientRequest;
import pharmalink.app.features.profil.dto.ProfilPatientResponse;
import pharmalink.app.features.profil.dto.MettreAJourProfilPatientRequest;
import pharmalink.app.features.profil.service.ProfilPatientService;

@RestController
@RequestMapping("/api/patient/profile")
@RequiredArgsConstructor
// Exposes patient profile read and update endpoints.
public class PatientProfilController {

    private final ProfilPatientService patientProfileService;

    @GetMapping
// Returns the profile of the currently authenticated patient.
    public ResponseEntity<ProfilPatientResponse> getProfile() {
        return ResponseEntity.ok(patientProfileService.getProfile());
    }

    @PutMapping
// Updates the profile of the currently authenticated patient.
    public ResponseEntity<ProfilPatientResponse> updateProfile(
            @Valid @RequestBody MettreAJourProfilPatientRequest request
    ) {
        return ResponseEntity.ok(patientProfileService.updateProfile(request));
    }

    @PatchMapping("/location")
// Persists location coordinates for the currently authenticated patient.
    public ResponseEntity<ProfilPatientResponse> updateLocation(
            @Valid @RequestBody MettreAJourPositionPatientRequest request
    ) {
        return ResponseEntity.ok(patientProfileService.updateLocation(request));
    }
}


