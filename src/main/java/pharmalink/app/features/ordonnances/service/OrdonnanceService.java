package pharmalink.app.features.ordonnances.service;

import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.features.ordonnances.dto.OrdonnanceResponse;

// Declares ordonnance upload and extraction operations.
public interface OrdonnanceService {

    /**
     * Creates an ordonnance from multipart payload containing file and/or image URL.
     */
    OrdonnanceResponse createOrdonnance(MultipartFile imageFile, String imageUrl);

    /**
     * Creates an ordonnance from a URL-only payload.
     */
    OrdonnanceResponse createOrdonnanceFromUrl(String imageUrl);

    /**
     * Triggers extraction for one ordonnance id of the authenticated patient.
     */
    OrdonnanceResponse extract(String ordonnanceId);

    /**
     * Returns the ordonnance image for one ordonnance owned by the authenticated patient.
     */
    OrdonnanceImageContent getImage(String ordonnanceId);
}


