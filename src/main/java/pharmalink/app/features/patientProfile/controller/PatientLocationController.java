package pharmalink.app.features.patientProfile.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.patientProfile.dto.UpdatePatientLocationRequest;
import pharmalink.app.features.patientProfile.service.PatientLocationService;

@RestController
@RequestMapping("/api/patient/location")
@RequiredArgsConstructor
// Expose la mise a jour de position du patient connecte.
public class PatientLocationController {

    private final PatientLocationService patientLocationService;

    @PutMapping
    // Enregistre la position du patient authentifie.
    public ResponseEntity<MessageResponse> updateLocation(
            @Valid @RequestBody UpdatePatientLocationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                patientLocationService.updateLocation(authentication.getName(), request)
        );
    }
}
