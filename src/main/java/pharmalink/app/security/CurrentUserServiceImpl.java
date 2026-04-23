package pharmalink.app.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.PatientRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;

@Service
@RequiredArgsConstructor
// Resolves the current authenticated account from Spring Security and the database.
public class CurrentUserServiceImpl implements CurrentUserService {

    private final UtilisateurRepository utilisateurRepository;
    private final PatientRepository patientRepository;

    @Override
    // Resolves authenticated email from the current security context.
    public String getAuthenticatedEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new UnauthorizedException("Authentication is required.");
        }

        return authentication.getName();
    }

    @Override
    // Loads the authenticated user account from its email.
    public Utilisateur getAuthenticatedUser() {
        String email = getAuthenticatedEmail();

        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated account not found."));
    }

    @Override
    // Loads the authenticated patient account from its email.
    public Patient getAuthenticatedPatient() {
        String email = getAuthenticatedEmail();

        return patientRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Patient account not found for authenticated user."));
    }

    @Override
    // Returns the role of the authenticated user.
    public Role getAuthenticatedRole() {
        return getAuthenticatedUser().getRole();
    }
}
