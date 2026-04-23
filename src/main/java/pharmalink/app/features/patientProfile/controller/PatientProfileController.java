package pharmalink.app.features.patientProfile.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.patientProfile.dto.PatientProfileResponse;
import pharmalink.app.features.patientProfile.dto.UpdatePatientLocationRequest;
import pharmalink.app.features.patientProfile.dto.UpdatePatientProfileRequest;
import pharmalink.app.features.patientProfile.service.PatientProfileService;

@RestController
@RequiredArgsConstructor
// Exposes patient profile and location endpoints from one patient profile feature.
public class PatientProfileController {

    private final PatientProfileService patientProfileService;

    @GetMapping("/api/patient/profile")
    // Returns the profile of the currently authenticated patient.
    public ResponseEntity<PatientProfileResponse> getProfile() {
        return ResponseEntity.ok(patientProfileService.getProfile());
    }

    @PutMapping("/api/patient/profile")
    // Updates the profile of the currently authenticated patient.
    public ResponseEntity<PatientProfileResponse> updateProfile(
            @Valid @RequestBody UpdatePatientProfileRequest request
    ) {
        return ResponseEntity.ok(patientProfileService.updateProfile(request));
    }

    @PatchMapping("/api/patient/profile/location")
    // Updates patient coordinates and returns the refreshed patient profile.
    public ResponseEntity<PatientProfileResponse> updateProfileLocation(
            @Valid @RequestBody UpdatePatientLocationRequest request
    ) {
        return ResponseEntity.ok(patientProfileService.updateLocation(request));
    }

    @PutMapping("/api/patient/location")
    // Keeps the legacy location endpoint while using the unified patient profile service.
    public ResponseEntity<MessageResponse> updateLocation(
            @Valid @RequestBody UpdatePatientLocationRequest request
    ) {
        return ResponseEntity.ok(patientProfileService.updateLocationMessage(request));
    }
}
