package pharmalink.app.features.myProfile.service;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

// Transporte la photo de profil authentifiee et ses metadonnees HTTP.
public record ProfilePhotoContent(
        Resource resource,
        MediaType mediaType,
        String fileName
) {
}
