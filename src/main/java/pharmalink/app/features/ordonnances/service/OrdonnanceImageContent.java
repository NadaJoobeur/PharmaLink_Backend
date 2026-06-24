package pharmalink.app.features.ordonnances.service;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

// Encapsulates one ordonnance image response for the authenticated patient.
public record OrdonnanceImageContent(
        Resource resource,
        MediaType mediaType,
        String fileName
) {
}
