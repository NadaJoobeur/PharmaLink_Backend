package pharmalink.app.features.shared.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.repository.PatientRepository;

@Service
@RequiredArgsConstructor
// Default implementation to resolve current authenticated patient.
public class ProviderPatientConnecteImpl implements ProviderPatientConnecte {

    private final PatientRepository patientRepository;

    @Override
// Resolves authenticated email from current security context.
    public String getAuthenticatedEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new UnauthorizedException("Authentication is required.");
        }
        return authentication.getName();
    }

    @Override
// Resolves the authenticated patient account from its email.
    public Patient getAuthenticatedPatient() {
        String email = getAuthenticatedEmail();
        return patientRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Patient account not found for authenticated user."));
    }
}


