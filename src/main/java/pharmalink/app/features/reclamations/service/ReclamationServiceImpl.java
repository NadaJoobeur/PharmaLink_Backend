package pharmalink.app.features.reclamations.service;

import java.util.List;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.domain.notifications.model.TypeNotification;
import pharmalink.app.domain.notifications.repository.NotificationUtilisateurRepository;
import pharmalink.app.domain.reclamations.model.Reclamation;
import pharmalink.app.domain.reclamations.model.RoleSourceReclamation;
import pharmalink.app.domain.reclamations.model.StatutReclamation;
import pharmalink.app.domain.reclamations.model.TypeReclamation;
import pharmalink.app.domain.reclamations.repository.ReclamationRepository;
import pharmalink.app.features.reclamations.dto.CreerReclamationRequest;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;
import pharmalink.app.features.reclamations.dto.TraiterReclamationRequest;
import pharmalink.app.features.reclamations.mapper.ReclamationMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements reclamation creation and listing workflows.
public class ReclamationServiceImpl implements ReclamationService {

    private final ReclamationRepository reclamationRepository;
    private final ReclamationMapper reclamationMapper;
    private final CurrentUserService currentUserService;
    private final UtilisateurRepository utilisateurRepository;
    private final NotificationUtilisateurRepository notificationUtilisateurRepository;

    @Override
    @Transactional
    public void deleteCurrentUserReclamation(Long id) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        String authenticatedEmail = currentUserService.getAuthenticatedEmail();

        Reclamation reclamation = reclamationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réclamation introuvable : " + id));

        if (!reclamation.getSenderEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new UnauthorizedException("Accès refusé à la réclamation : " + id);
        }

        notificationUtilisateurRepository.deleteByUtilisateurIdAndReservationIdAndType(
                authenticatedUser.getId(),
                reclamation.getId(),
                TypeNotification.ALERT
        );

        reclamationRepository.delete(reclamation);
    }


    @Override
    @Transactional
    // Creates a reclamation after applying request contract validations.
    public ReclamationResponse create(CreerReclamationRequest request) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        String authenticatedEmail = currentUserService.getAuthenticatedEmail().trim().toLowerCase();
        String senderEmail = request.getSenderEmail().trim().toLowerCase();

        if (!authenticatedEmail.equals(senderEmail)) {
            throw new BadRequestException("senderEmail must match authenticated user email");
        }

        RoleSourceReclamation sourceRole = resolveAuthenticatedSourceRole(authenticatedUser, request.getSourceRole());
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
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        String authenticatedEmail = currentUserService.getAuthenticatedEmail();

        return reclamationRepository.findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(authenticatedEmail)
                .stream()
                .map(reclamationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReclamationResponse> getAllReclamationsForAdmin() {
        return reclamationRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(reclamationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ReclamationResponse respondToReclamation(Long reclamationId, TraiterReclamationRequest request) {
        Reclamation reclamation = reclamationRepository.findById(reclamationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reclamation not found with id: " + reclamationId));

        String response = normalizeResponse(request.getResponse());
        StatutReclamation nextStatus = StatutReclamation.fromApiValue(request.getNextStatus());

        if (nextStatus == StatutReclamation.OPEN) {
            throw new BadRequestException("nextStatus must be en_cours or traitee");
        }

        reclamation.setResponse(response);
        reclamation.setStatus(nextStatus);
        reclamation.setRespondedAt(LocalDateTime.now());

        Reclamation savedReclamation = reclamationRepository.save(reclamation);
        createStatusChangeNotification(savedReclamation);
        return reclamationMapper.toResponse(savedReclamation);
    }

    @Override
    @Transactional(readOnly = true)
    // Returns one reclamation after verifying that it belongs to the authenticated sender.
    public ReclamationResponse getById(Long id) {
        String authenticatedEmail = currentUserService.getAuthenticatedEmail();
        Reclamation reclamation = reclamationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réclamation introuvable : " + id));

        if (!reclamation.getSenderEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new UnauthorizedException("Accès refusé à la réclamation : " + id);
        }

        return reclamationMapper.toResponse(reclamation);
    }

    // Requires the matching assistant permission before shared reclamation actions.
    private void requireAssistantPermissionIfNeeded(Utilisateur authenticatedUser, PermissionAssistant permission) {
        if (!(authenticatedUser instanceof Assistant assistant)) {
            return;
        }

        if (!assistant.getPermissions().contains(permission)) {
            throw new UnauthorizedException("Assistant permission is required for reclamation management.");
        }
    }

    // Resolves the persisted source role from the authenticated account and rejects mismatches.
    private RoleSourceReclamation resolveAuthenticatedSourceRole(Utilisateur authenticatedUser, String requestedSourceRole) {
        RoleSourceReclamation authenticatedSourceRole = switch (authenticatedUser.getRole()) {
            case PATIENT -> RoleSourceReclamation.PATIENT;
            case PHARMACIEN -> RoleSourceReclamation.PHARMACIEN;
            case ASSISTANT -> RoleSourceReclamation.ASSISTANT;
            default -> throw new UnauthorizedException("Current role is not allowed to create reclamations.");
        };

        RoleSourceReclamation requestedRole = RoleSourceReclamation.fromApiValue(requestedSourceRole);

        if (requestedRole != authenticatedSourceRole) {
            throw new BadRequestException("sourceRole must match authenticated user role");
        }

        return authenticatedSourceRole;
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

    // Validates and normalizes admin response text.
    private String normalizeResponse(String response) {
        if (response == null || response.isBlank()) {
            throw new BadRequestException("response is required");
        }

        String normalized = response.trim();
        if (normalized.length() < 5 || normalized.length() > 2000) {
            throw new BadRequestException("response length must be between 5 and 2000");
        }

        return normalized;
    }

    // Emits one notification to reclamation sender when admin updates status.
    private void createStatusChangeNotification(Reclamation reclamation) {
        Utilisateur sender = utilisateurRepository
                .findByEmailIgnoreCase(reclamation.getSenderEmail())
                .orElse(null);

        if (sender == null) {
            return;
        }

        String statusLabel = toFrenchStatusLabel(reclamation.getStatus());

        // Pour le type AUTRE, affiche le libellé personnalisé saisi par l'utilisateur.
        String claimTypeLabel = (reclamation.getClaimType() == TypeReclamation.AUTRE
                && reclamation.getCustomClaimType() != null)
                ? reclamation.getCustomClaimType()
                : toFrenchClaimTypeLabel(reclamation.getClaimType());

        NotificationUtilisateur notification = new NotificationUtilisateur();
        notification.setUtilisateur(sender);
        notification.setType(TypeNotification.ALERT);
        notification.setTitle("Réclamation mise à jour");
        notification.setMessage(
                "Votre réclamation #" + reclamation.getId()
                + " (" + claimTypeLabel + ")"
                + " est maintenant " + statusLabel + "."
        );
        // reservationId réutilisé comme referenceId — permet au frontend de naviguer vers la réclamation.
        notification.setReservationId(reclamation.getId());
        notification.setRead(false);

        notificationUtilisateurRepository.save(notification);
    }

    // Retourne un libellé court en français pour chaque type de réclamation.
    private String toFrenchClaimTypeLabel(TypeReclamation claimType) {
        return switch (claimType) {
            case RESERVATION_SUIVI       -> "Réservation non mise à jour";
            case MEDICAMENT_INDISPONIBLE -> "Médicament non trouvé";
            case ORDONNANCE_VERIFICATION -> "Problème d'ordonnance";
            case RETARD_RETRAIT          -> "Retard de traitement";
            case FACTURATION             -> "Erreur de facturation";
            case COMPTE_PATIENT          -> "Blocage de compte patient";
            case STOCK_SYNC              -> "Incohérence de stock";
            case RESERVATION_QUEUE       -> "Flux des réservations";
            case ASSISTANT_ACCESS        -> "Accès assistant bloqué";
            case NOTIFICATION_BUG        -> "Notifications incorrectes";
            case CATALOGUE_UPDATE        -> "Mise à jour catalogue";
            case COMPTE_PHARMACIE        -> "Compte pharmacie";
            case AUTRE                   -> "Autre";
        };
    }

    // Retourne le libellé français du statut de réclamation affiché dans la notification.
    private String toFrenchStatusLabel(StatutReclamation status) {
        return switch (status) {
            case OPEN        -> "nouvelle";
            case IN_PROGRESS -> "en cours";
            case RESOLVED    -> "traitée";
        };
    }
}
