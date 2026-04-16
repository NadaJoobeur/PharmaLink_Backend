package pharmalink.app.features.shared.service;

import pharmalink.app.domain.comptes.model.Patient;

// Resolves the authenticated patient from security context.
public interface ProviderPatientConnecte {

    /**
     * Returns the authenticated user email from the security context.
     */
    String getAuthenticatedEmail();

    /**
     * Returns the authenticated patient entity, or throws when missing.
     */
    Patient getAuthenticatedPatient();
}


