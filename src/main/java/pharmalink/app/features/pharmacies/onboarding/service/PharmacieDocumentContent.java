package pharmalink.app.features.pharmacies.onboarding.service;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

// Transporte la ressource, son type MIME et son nom de fichier associe.
public record PharmacieDocumentContent(
        Resource resource,
        MediaType mediaType,
        String fileName
) {
}
