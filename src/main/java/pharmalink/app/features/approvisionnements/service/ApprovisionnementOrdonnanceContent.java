package pharmalink.app.features.approvisionnements.service;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

// Wraps one ordonnance file response for supply requests.
public record ApprovisionnementOrdonnanceContent(
        Resource resource,
        MediaType mediaType,
        String fileName
) {
}