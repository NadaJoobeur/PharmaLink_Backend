package pharmalink.app.features.reclamations.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.domain.reclamations.model.Reclamation;
import pharmalink.app.domain.reclamations.model.RoleSourceReclamation;
import pharmalink.app.domain.reclamations.model.TypeReclamation;
import pharmalink.app.domain.reclamations.repository.ReclamationRepository;
import pharmalink.app.features.reclamations.dto.CreerReclamationRequest;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;
import pharmalink.app.features.reclamations.mapper.ReclamationMapper;
import pharmalink.app.features.shared.service.ProviderPatientConnecte;

@Service
@RequiredArgsConstructor
// Implements reclamation creation and listing workflows.
public class ReclamationServiceImpl implements ReclamationService {

    private final ReclamationRepository reclamationRepository;
    private final ReclamationMapper reclamationMapper;
    private final ProviderPatientConnecte currentPatientProvider;

    @Override
    @Transactional
// Creates a reclamation after applying request contract validations.
    public ReclamationResponse create(CreerReclamationRequest request) {
        String authenticatedEmail = currentPatientProvider.getAuthenticatedEmail().trim().toLowerCase();
        String senderEmail = request.getSenderEmail().trim().toLowerCase();

        if (!authenticatedEmail.equals(senderEmail)) {
            throw new BadRequestException("senderEmail must match authenticated user email");
        }

        RoleSourceReclamation sourceRole = RoleSourceReclamation.fromApiValue(request.getSourceRole());
        TypeReclamation claimType = TypeReclamation.fromApiValue(request.getClaimType());

        String message = request.getMessage().trim();
        if (message.length() < 20 || message.length() > 1000) {
            throw new BadRequestException("message length must be between 20 and 1000");
        }

        String customClaimType = normalizeCustomClaimType(claimType, request.getCustomClaimType());

        Reclamation reclamation = new Reclamation();
        reclamation.setSourceRole(sourceRole);
        reclamation.setSenderName(request.getSenderName().trim());
        reclamation.setSenderEmail(senderEmail);
        reclamation.setPharmacyName(normalizePharmacyName(request.getPharmacyName()));
        reclamation.setClaimType(claimType);
        reclamation.setCustomClaimType(customClaimType);
        reclamation.setMessage(message);

        Reclamation savedReclamation = reclamationRepository.save(reclamation);
        return reclamationMapper.toResponse(savedReclamation);
    }

    @Override
    @Transactional(readOnly = true)
// Returns reclamations for the authenticated sender email.
    public List<ReclamationResponse> getCurrentUserReclamations() {
        String authenticatedEmail = currentPatientProvider.getAuthenticatedEmail();

        return reclamationRepository.findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(authenticatedEmail)
                .stream()
                .map(reclamationMapper::toResponse)
                .toList();
    }

// Applies conditional validation for custom claim type field.
    private String normalizeCustomClaimType(TypeReclamation claimType, String customClaimType) {
        if (claimType != TypeReclamation.AUTRE) {
            return null;
        }

        if (customClaimType == null || customClaimType.isBlank()) {
            throw new BadRequestException("customClaimType is required when claimType is autre");
        }

        String normalized = customClaimType.trim();
        if (normalized.length() < 3 || normalized.length() > 120) {
            throw new BadRequestException("customClaimType length must be between 3 and 120");
        }

        return normalized;
    }

// Normalizes optional pharmacy name.
    private String normalizePharmacyName(String pharmacyName) {
        if (pharmacyName == null || pharmacyName.isBlank()) {
            return null;
        }

        return pharmacyName.trim();
    }
}


