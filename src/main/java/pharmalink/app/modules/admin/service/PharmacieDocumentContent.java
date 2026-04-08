package pharmalink.app.modules.admin.service;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

public record PharmacieDocumentContent(
        Resource resource,
        MediaType mediaType,
        String fileName
) {
}
