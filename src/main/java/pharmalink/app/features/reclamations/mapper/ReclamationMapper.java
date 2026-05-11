package pharmalink.app.features.reclamations.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.reclamations.model.Reclamation;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;

@Component
// Maps reclamation entities into API response DTOs.
public class ReclamationMapper {

    // Converts one persisted reclamation into response payload.
    public ReclamationResponse toResponse(Reclamation reclamation) {
        return ReclamationResponse.builder()
                .id(reclamation.getId())
                .senderUserId(reclamation.getSenderUser() != null ? reclamation.getSenderUser().getId() : null)
                .sourceRole(reclamation.getSourceRole().toApiValue())
                .senderName(reclamation.getSenderName())
                .senderEmail(reclamation.getSenderEmail())
                .pharmacyName(reclamation.getPharmacyName())
                .claimType(reclamation.getClaimType().toApiValue())
                .customClaimType(reclamation.getCustomClaimType())
                .message(reclamation.getMessage())
                .status(reclamation.getStatus().toApiValue())
                .response(reclamation.getResponse())
                .respondedAt(reclamation.getRespondedAt())
                .createdAt(reclamation.getCreatedAt())
                .build();
    }
}
