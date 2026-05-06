package pharmalink.app.features.reclamations.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.domain.notifications.model.TypeNotification;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.notifications.repository.NotificationUtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.notifications.service.NotificationPharmacieService;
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

    private static final List<RoleSourceReclamation> PHARMACY_SHARED_SOURCE_ROLES = List.of(
            RoleSourceReclamation.PHARMACIEN,
            RoleSourceReclamation.ASSISTANT
    );

    private final ReclamationRepository reclamationRepository;
    private final ReclamationMapper reclamationMapper;
    private final CurrentUserService currentUserService;
    private final UtilisateurRepository utilisateurRepository;
    private final NotificationUtilisateurRepository notificationUtilisateurRepository;
    private final PharmacieRepository pharmacieRepository;
    private final ReclamationStreamPublisher reclamationStreamPublisher;
    private final NotificationPharmacieService notificationPharmacieService;

    @Override
    @Transactional
    public void deleteCurrentUserReclamation(Long id) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        Reclamation reclamation = reclamationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reclamation introuvable : " + id));

        ReclamationResponse deletedSnapshot = reclamationMapper.toResponse(reclamation);
        Pharmacie linkedPharmacy = shouldBroadcastToPharmacyStaff(reclamation) ? reclamation.getPharmacie() : null;

        if (authenticatedUser.getRole() == Role.PATIENT) {
            String authenticatedEmail = currentUserService.getAuthenticatedEmail();

            if (!reclamation.getSenderEmail().equalsIgnoreCase(authenticatedEmail)) {
                throw new UnauthorizedException("Acces refuse a la reclamation : " + id);
            }
        } else if (authenticatedUser instanceof EmployePharmacie employePharmacie) {
            if (!canStaffManageReclamation(employePharmacie, reclamation)) {
                throw new UnauthorizedException("Acces refuse a la reclamation : " + id);
            }
        } else {
            throw new UnauthorizedException("Current role is not allowed to delete reclamations.");
        }

        deleteSenderStatusNotifications(reclamation);

        reclamationRepository.delete(reclamation);

        if (linkedPharmacy != null) {
            reclamationStreamPublisher.publishDeleted(
                    linkedPharmacy,
                    deletedSnapshot,
                    resolveAuthenticatedSenderName(authenticatedUser)
            );
        }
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
        Pharmacie linkedPharmacy = resolveLinkedPharmacy(authenticatedUser, request.getPharmacyName());

        Reclamation reclamation = new Reclamation();
        reclamation.setSourceRole(sourceRole);
        reclamation.setSenderName(resolveAuthenticatedSenderName(authenticatedUser));
        reclamation.setSenderEmail(authenticatedEmail);
        reclamation.setPharmacie(linkedPharmacy);
        reclamation.setPharmacyName(resolvePharmacyNameSnapshot(linkedPharmacy, request.getPharmacyName()));
        reclamation.setClaimType(claimType);
        reclamation.setCustomClaimType(customClaimType);
        reclamation.setMessage(message);

        Reclamation savedReclamation = reclamationRepository.save(reclamation);
        ReclamationResponse response = reclamationMapper.toResponse(savedReclamation);

        if (shouldBroadcastToPharmacyStaff(savedReclamation)) {
            reclamationStreamPublisher.publishCreated(
                    savedReclamation.getPharmacie(),
                    response,
                    response.getSenderName()
            );
        }

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    // Returns reclamations visible to the authenticated account.
    public List<ReclamationResponse> getCurrentUserReclamations() {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        List<Reclamation> visibleReclamations = resolveVisibleReclamations(authenticatedUser);

        return visibleReclamations.stream()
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
        ReclamationResponse mappedResponse = reclamationMapper.toResponse(savedReclamation);

        createStatusChangeNotification(savedReclamation);

        if (shouldBroadcastToPharmacyStaff(savedReclamation)) {
            createPharmacyResponseNotification(savedReclamation);
            reclamationStreamPublisher.publishUpdated(
                    savedReclamation.getPharmacie(),
                    mappedResponse,
                    "Administration"
            );
        }

        return mappedResponse;
    }

    @Override
    @Transactional(readOnly = true)
    // Returns one reclamation after verifying access against patient or pharmacy scope.
    public ReclamationResponse getById(Long id) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        Reclamation reclamation = resolveVisibleReclamation(authenticatedUser, id);
        return reclamationMapper.toResponse(reclamation);
    }

    private void requireAssistantPermissionIfNeeded(Utilisateur authenticatedUser, PermissionAssistant permission) {
        if (!(authenticatedUser instanceof Assistant assistant)) {
            return;
        }

        if (!assistant.getPermissions().contains(permission)) {
            throw new UnauthorizedException("Assistant permission is required for reclamation management.");
        }
    }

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

    private String resolveAuthenticatedSenderName(Utilisateur authenticatedUser) {
        String fullName = ((authenticatedUser.getPrenom() == null ? "" : authenticatedUser.getPrenom()) + " "
                + (authenticatedUser.getNom() == null ? "" : authenticatedUser.getNom()))
                .trim();

        if (fullName.isBlank()) {
            throw new BadRequestException("Authenticated user name is missing.");
        }

        return fullName;
    }

    private Pharmacie resolveLinkedPharmacy(Utilisateur authenticatedUser, String requestedPharmacyName) {
        if (authenticatedUser instanceof EmployePharmacie employePharmacie) {
            return employePharmacie.getPharmacie();
        }

        String normalizedPharmacyName = normalizePharmacyName(requestedPharmacyName);

        if (normalizedPharmacyName == null) {
            return null;
        }

        return pharmacieRepository.findFirstByNomIgnoreCase(normalizedPharmacyName)
                .orElseThrow(() -> new BadRequestException("pharmacyName does not match any known pharmacy"));
    }

    private String resolvePharmacyNameSnapshot(Pharmacie linkedPharmacy, String requestedPharmacyName) {
        if (linkedPharmacy != null) {
            return linkedPharmacy.getNom();
        }

        return normalizePharmacyName(requestedPharmacyName);
    }

    private List<Reclamation> resolveVisibleReclamations(Utilisateur authenticatedUser) {
        if (authenticatedUser.getRole() == Role.PATIENT) {
            String authenticatedEmail = currentUserService.getAuthenticatedEmail();
            return reclamationRepository.findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(authenticatedEmail);
        }

        if (authenticatedUser instanceof EmployePharmacie employePharmacie) {
            return reclamationRepository.findByPharmacieIdAndSourceRoleInOrderByCreatedAtDesc(
                    employePharmacie.getPharmacie().getId(),
                    PHARMACY_SHARED_SOURCE_ROLES
            );
        }

        throw new UnauthorizedException("Current role is not allowed to access reclamations.");
    }

    private Reclamation resolveVisibleReclamation(Utilisateur authenticatedUser, Long reclamationId) {
        if (authenticatedUser.getRole() == Role.PATIENT) {
            String authenticatedEmail = currentUserService.getAuthenticatedEmail();

            return reclamationRepository.findByIdAndSenderEmailIgnoreCase(reclamationId, authenticatedEmail)
                    .orElseThrow(() -> new UnauthorizedException("Acces refuse a la reclamation : " + reclamationId));
        }

        if (authenticatedUser instanceof EmployePharmacie employePharmacie) {
            return reclamationRepository.findByIdAndPharmacieIdAndSourceRoleIn(
                            reclamationId,
                            employePharmacie.getPharmacie().getId(),
                            PHARMACY_SHARED_SOURCE_ROLES
                    )
                    .orElseThrow(() -> new UnauthorizedException("Acces refuse a la reclamation : " + reclamationId));
        }

        throw new UnauthorizedException("Current role is not allowed to access reclamations.");
    }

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

    private String normalizePharmacyName(String pharmacyName) {
        if (pharmacyName == null || pharmacyName.isBlank()) {
            return null;
        }

        return pharmacyName.trim();
    }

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

    private void createStatusChangeNotification(Reclamation reclamation) {
        Utilisateur sender = utilisateurRepository
                .findByEmailIgnoreCase(reclamation.getSenderEmail())
                .orElse(null);

        if (sender == null) {
            return;
        }

        String statusLabel = toFrenchStatusLabel(reclamation.getStatus());

        String claimTypeLabel = (reclamation.getClaimType() == TypeReclamation.AUTRE
                && reclamation.getCustomClaimType() != null)
                ? reclamation.getCustomClaimType()
                : toFrenchClaimTypeLabel(reclamation.getClaimType());

        NotificationUtilisateur notification = new NotificationUtilisateur();
        notification.setUtilisateur(sender);
        notification.setType(TypeNotification.ALERT);
        notification.setTitle("Reclamation mise a jour");
        notification.setMessage(
                "Votre reclamation #" + reclamation.getId()
                        + " (" + claimTypeLabel + ")"
                        + " est maintenant " + statusLabel + "."
        );
        notification.setReservationId(reclamation.getId());
        notification.setRead(false);

        notificationUtilisateurRepository.save(notification);
    }

    private void deleteSenderStatusNotifications(Reclamation reclamation) {
        utilisateurRepository.findByEmailIgnoreCase(reclamation.getSenderEmail())
                .ifPresent(sender -> notificationUtilisateurRepository.deleteByUtilisateurIdAndReservationIdAndType(
                        sender.getId(),
                        reclamation.getId(),
                        TypeNotification.ALERT
                ));
    }

    private void createPharmacyResponseNotification(Reclamation reclamation) {
        Pharmacie pharmacie = reclamation.getPharmacie();

        if (pharmacie == null) {
            return;
        }

        String claimTypeLabel = (reclamation.getClaimType() == TypeReclamation.AUTRE
                && reclamation.getCustomClaimType() != null)
                ? reclamation.getCustomClaimType()
                : toFrenchClaimTypeLabel(reclamation.getClaimType());

        String title = "Reponse admin recue";
        String message = "La reclamation #" + reclamation.getId() + " a recu une reponse de l'administration.";
        String details = "Expediteur : " + reclamation.getSenderName()
                + "\nType : " + claimTypeLabel
                + "\nStatut : " + toFrenchStatusLabel(reclamation.getStatus())
                + (reclamation.getResponse() == null || reclamation.getResponse().isBlank()
                ? ""
                : "\nReponse : " + reclamation.getResponse());

        notificationPharmacieService.creerNotification(
                pharmacie,
                TypeNotificationPharmacie.RECLAMATION,
                title,
                message,
                details,
                reclamation.getId()
        );
    }

    private boolean shouldBroadcastToPharmacyStaff(Reclamation reclamation) {
        return reclamation.getPharmacie() != null && isSharedWithPharmacyStaff(reclamation);
    }

    private boolean isSharedWithPharmacyStaff(Reclamation reclamation) {
        return PHARMACY_SHARED_SOURCE_ROLES.contains(reclamation.getSourceRole());
    }

    private boolean canStaffManageReclamation(EmployePharmacie employePharmacie, Reclamation reclamation) {
        Pharmacie reclamationPharmacy = reclamation.getPharmacie();

        return reclamationPharmacy != null
                && reclamationPharmacy.getId() != null
                && reclamationPharmacy.getId().equals(employePharmacie.getPharmacie().getId())
                && isSharedWithPharmacyStaff(reclamation);
    }

    private String toFrenchClaimTypeLabel(TypeReclamation claimType) {
        return switch (claimType) {
            case RESERVATION_SUIVI       -> "Reservation non mise a jour";
            case MEDICAMENT_INDISPONIBLE -> "Medicament non trouve";
            case ORDONNANCE_VERIFICATION -> "Probleme d'ordonnance";
            case RETARD_RETRAIT          -> "Retard de traitement";
            case FACTURATION             -> "Erreur de facturation";
            case COMPTE_PATIENT          -> "Blocage de compte patient";
            case STOCK_SYNC              -> "Incoherence de stock";
            case RESERVATION_QUEUE       -> "Flux des reservations";
            case ASSISTANT_ACCESS        -> "Acces assistant bloque";
            case NOTIFICATION_BUG        -> "Notifications incorrectes";
            case CATALOGUE_UPDATE        -> "Mise a jour catalogue";
            case COMPTE_PHARMACIE        -> "Compte pharmacie";
            case AUTRE                   -> "Autre";
        };
    }

    private String toFrenchStatusLabel(StatutReclamation status) {
        return switch (status) {
            case OPEN        -> "nouvelle";
            case IN_PROGRESS -> "en cours";
            case RESOLVED    -> "traitee";
        };
    }
}
