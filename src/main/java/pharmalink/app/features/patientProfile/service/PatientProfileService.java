package pharmalink.app.features.patientProfile.service;

import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.patientProfile.dto.PatientProfileResponse;
import pharmalink.app.features.patientProfile.dto.UpdatePatientLocationRequest;
import pharmalink.app.features.patientProfile.dto.UpdatePatientProfileRequest;

// Declares patient profile read, update and location use cases.
public interface PatientProfileService {

    // Returns profile details for the authenticated patient.
    PatientProfileResponse getProfile();

    // Updates profile details for the authenticated patient.
    PatientProfileResponse updateProfile(UpdatePatientProfileRequest request);

    // Updates saved patient location coordinates and returns the full profile.
    PatientProfileResponse updateLocation(UpdatePatientLocationRequest request);

    // Updates saved patient location coordinates and returns a legacy message response.
    MessageResponse updateLocationMessage(UpdatePatientLocationRequest request);
}
