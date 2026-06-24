package pharmalink.app.features.reclamations.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
import pharmalink.app.domain.notifications.repository.NotificationUtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.reclamations.model.Reclamation;
import pharmalink.app.domain.reclamations.model.RoleSourceReclamation;
import pharmalink.app.domain.reclamations.model.StatutReclamation;
import pharmalink.app.domain.reclamations.model.TypeReclamation;
import pharmalink.app.domain.reclamations.repository.ReclamationRepository;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.mapper.NotificationMapper;
import pharmalink.app.features.notifications.service.AsyncPushSender;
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
    private final PharmacieRepository pharmacieRepository;
    private final ReclamationStreamPublisher reclamationStreamPublisher;
    // Utilisé pour envoyer la push async après commit — évite tout blocage du thread HTTP.
    private final AsyncPushSender asyncPushSender;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public void deleteCurrentUserReclamation(Long id) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        Reclamation reclamation = resolveOwnedReclamation(authenticatedUser, id);
        ReclamationResponse deletedSnapshot = reclamationMapper.toResponse(reclamation);

        deleteSenderStatusNotifications(reclamation);
        reclamationRepository.delete(reclamation);

        if (shouldPublishStaffReclamationEvent(reclamation) && authenticatedUser.getId() != null) {
            reclamationStreamPublisher.publishDeleted(
                    authenticatedUser.getId(),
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
        reclamation.setSenderUser(authenticatedUser);
        reclamation.setPharmacie(linkedPharmacy);
        reclamation.setPharmacyName(resolvePharmacyNameSnapshot(linkedPharmacy, request.getPharmacyName()));
        reclamation.setClaimType(claimType);
        reclamation.setCustomClaimType(customClaimType);
        reclamation.setMessage(message);

        Reclamation savedReclamation = reclamationRepository.save(reclamation);
        ReclamationResponse response = reclamationMapper.toResponse(savedReclamation);

        if (shouldPublishStaffReclamationEvent(savedReclamation) && authenticatedUser.getId() != null) {
            reclamationStreamPublisher.publishCreated(
                    authenticatedUser.getId(),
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

        return resolveOwnedReclamations(authenticatedUser).stream()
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

        if (reclamation.getStatus() == StatutReclamation.RESOLVED
                && nextStatus == StatutReclamation.IN_PROGRESS) {
            throw new BadRequestException("Une reclamation traitee ne peut plus etre remise en cours.");
        }

        reclamation.setResponse(response);
        reclamation.setStatus(nextStatus);
        reclamation.setRespondedAt(LocalDateTime.now());

        Reclamation savedReclamation = reclamationRepository.save(reclamation);
        Utilisateur owner = resolveReclamationOwner(savedReclamation);

        if (savedReclamation.getSenderUser() == null && owner != null) {
            savedReclamation.setSenderUser(owner);
        }

        ReclamationResponse mappedResponse = reclamationMapper.toResponse(savedReclamation);

        NotificationUtilisateur statusNotification = createStatusChangeNotification(savedReclamation, owner);
        scheduleReclamationPushAfterCommit(statusNotification, owner != null ? owner.getId() : null);

        if (shouldPublishStaffReclamationEvent(savedReclamation) && owner != null && owner.getId() != null) {
            reclamationStreamPublisher.publishUpdated(
                    owner.getId(),
                    mappedResponse,
                    "Administration"
            );
        }

        return mappedResponse;
    }

    @Override
    @Transactional(readOnly = true)
    // Returns one reclamation after verifying direct ownership.
    public ReclamationResponse getById(Long id) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RECLAMATIONS);

        Reclamation reclamation = resolveOwnedReclamation(authenticatedUser, id);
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

    private List<Reclamation> resolveOwnedReclamations(Utilisateur authenticatedUser) {
        ensureReclamationOwnershipAccessAllowed(authenticatedUser);

        Long authenticatedUserId = authenticatedUser.getId();
        String authenticatedEmail = currentUserService.getAuthenticatedEmail();

        if (authenticatedUserId != null) {
            return reclamationRepository.findBySenderUserIdOrSenderEmailIgnoreCaseOrderByCreatedAtDesc(
                    authenticatedUserId,
                    authenticatedEmail
            );
        }

        return reclamationRepository.findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(authenticatedEmail);
    }

    private Reclamation resolveOwnedReclamation(Utilisateur authenticatedUser, Long reclamationId) {
        ensureReclamationOwnershipAccessAllowed(authenticatedUser);

        Long authenticatedUserId = authenticatedUser.getId();
        if (authenticatedUserId != null) {
            Reclamation ownedByUserId = reclamationRepository
                    .findByIdAndSenderUserId(reclamationId, authenticatedUserId)
                    .orElse(null);

            if (ownedByUserId != null) {
                return ownedByUserId;
            }
        }

        String authenticatedEmail = currentUserService.getAuthenticatedEmail();

        return reclamationRepository.findByIdAndSenderEmailIgnoreCase(reclamationId, authenticatedEmail)
                .orElseThrow(() -> new UnauthorizedException("Acces refuse a la reclamation : " + reclamationId));
    }

    private void ensureReclamationOwnershipAccessAllowed(Utilisateur authenticatedUser) {
        Role role = authenticatedUser.getRole();

        if (role == Role.PATIENT || role == Role.PHARMACIEN || role == Role.ASSISTANT) {
            return;
        }

        throw new UnauthorizedException("Current role is not allowed to access reclamations.");
    }

    private Utilisateur resolveReclamationOwner(Reclamation reclamation) {
        if (reclamation.getSenderUser() != null) {
            return reclamation.getSenderUser();
        }

        return utilisateurRepository.findByEmailIgnoreCase(reclamation.getSenderEmail())
                .orElse(null);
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

    // Crée et persiste la notification de changement de statut — retourne l'entité sauvegardée.
   private NotificationUtilisateur createStatusChangeNotification(Reclamation reclamation, Utilisateur owner) {
    if (owner == null) {
        return null;
    }

    String statusLabel = toFrenchStatusLabel(reclamation.getStatus());
    String claimTypeLabel = (reclamation.getClaimType() == TypeReclamation.AUTRE
            && reclamation.getCustomClaimType() != null)
            ? reclamation.getCustomClaimType()
            : toFrenchClaimTypeLabel(reclamation.getClaimType());

    NotificationUtilisateur notification = new NotificationUtilisateur();
    notification.setUtilisateur(owner);
    notification.setType(TypeNotification.ALERT);
    notification.setTitle("Réponse de l'administration reçue");
    notification.setMessage(
            "Une réponse a été ajoutée à votre réclamation #"
                    + reclamation.getId()
                    + " (" + claimTypeLabel + "). Nouveau statut : "
                    + statusLabel + "."
    );
    notification.setReservationId(reclamation.getId());
    notification.setRead(false);

    return notificationUtilisateurRepository.save(notification);
}

    private void deleteSenderStatusNotifications(Reclamation reclamation) {
        Utilisateur owner = resolveReclamationOwner(reclamation);
        if (owner == null || owner.getId() == null) {
            return;
        }

        notificationUtilisateurRepository.deleteByUtilisateurIdAndReservationIdAndType(
                owner.getId(),
                reclamation.getId(),
                TypeNotification.ALERT
        );
    }

    private boolean shouldPublishStaffReclamationEvent(Reclamation reclamation) {
        return reclamation.getSourceRole() == RoleSourceReclamation.PHARMACIEN
                || reclamation.getSourceRole() == RoleSourceReclamation.ASSISTANT;
    }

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
        case CATALOGUE_UPDATE        -> "Mise à jour du catalogue";
        case COMPTE_PHARMACIE        -> "Compte pharmacie";
        case AUTRE                   -> "Autre";
    };
}

    // Planifie l'envoi push au owner après commit — évite de pousser si la transaction échoue.
    private void scheduleReclamationPushAfterCommit(NotificationUtilisateur savedNotification, Long ownerId) {
        if (savedNotification == null || ownerId == null) {
            return;
        }

        NotificationResponse pushPayload = notificationMapper.toResponse(savedNotification);

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    asyncPushSender.sendUserPushAsync(ownerId, pushPayload);
                }
            });
            return;
        }

        asyncPushSender.sendUserPushAsync(ownerId, pushPayload);
    }

    private String toFrenchStatusLabel(StatutReclamation status) {
        return switch (status) {
            case OPEN        -> "nouvelle";
            case IN_PROGRESS -> "en cours";
            case RESOLVED    -> "traitée";
        };
    }
}
