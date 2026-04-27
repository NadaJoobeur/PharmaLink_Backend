package pharmalink.app.features.reservations.service;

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
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.TypeNotification;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.domain.ordonnances.model.StatutOrdonnance;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.reservations.model.LigneReservation;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.StatutReservation;
import pharmalink.app.domain.reservations.repository.ReservationRepository;
import pharmalink.app.features.reservations.dto.CreerReservationMedicamentRequest;
import pharmalink.app.features.reservations.dto.CreerReservationRequest;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.mapper.ReservationMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implémente le cycle de vie des réservations avec contrôle d'accès par rôle.
public class ReservationServiceImpl implements ReservationService {

    // Note : les constantes EnumSet de validation ont été déplacées dans StatutReservation
    // sous forme de matrice de transitions — voir peutTransitionnerVersStaff() et peutTransitionnerVersPatient().

    private final ReservationRepository reservationRepository;
    private final PharmacieRepository pharmacieRepository;
    private final MedicamentRepository medicationRepository;
    private final ReservationMapper reservationMapper;
    private final CurrentUserService currentUserService;
    private final NotificationPatientRepository notificationRepository;

    @Override
    @Transactional
    // Crée une réservation pour le patient authentifié.
    public ReservationResponse createReservation(CreerReservationRequest request) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Patient patient = exigerPatient(utilisateurConnecte);

        Long pharmacieId = parseIdentifiant(request.getPharmacyId(), "pharmacyId");
        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable avec l'identifiant : " + request.getPharmacyId()));

        Reservation reservation = new Reservation();
        reservation.setPatient(patient);
        reservation.setPharmacie(pharmacie);
        boolean hasOrdonnance = Boolean.TRUE.equals(request.getHasOrdonnance());
        reservation.setHasOrdonnance(hasOrdonnance);
        reservation.setStatus(StatutReservation.PENDING);

        String ordonnanceImageUrl = normaliserVersNull(request.getOrdonnanceImageUrl());
        validerPayloadOrdonnance(hasOrdonnance, ordonnanceImageUrl);

        for (CreerReservationMedicamentRequest medicamentRequest : request.getMedicaments()) {
            Long medicamentId = parseIdentifiant(
                    medicamentRequest.getMedicamentId(), "medications[].medicationId");
            Medicament medicament = medicationRepository.findById(medicamentId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Médicament introuvable avec l'identifiant : " + medicamentRequest.getMedicamentId()));

            LigneReservation ligne = new LigneReservation();
            ligne.setMedicament(medicament);
            ligne.setQuantity(medicamentRequest.getQuantity());
            reservation.addItem(ligne);
        }

        if (hasOrdonnance) {
            Ordonnance ordonnance = new Ordonnance();
            ordonnance.setPatient(patient);
            ordonnance.setImageUrl(ordonnanceImageUrl);
            ordonnance.setStatus(StatutOrdonnance.UPLOADED);
            ordonnance.setReservation(reservation);
            reservation.setOrdonnance(ordonnance);
        }

        Reservation reservationSauvegardee = reservationRepository.save(reservation);
        creerNotification(
                patient,
                reservationSauvegardee.getId(),
                "Réservation créée",
                "Votre réservation #" + reservationSauvegardee.getId() + " est en attente de confirmation."
        );

        return reservationMapper.toResponse(reservationSauvegardee);
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne toutes les réservations visibles pour l'utilisateur authentifié.
    public List<ReservationResponse> getReservations() {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Role role = utilisateurConnecte.getRole();

        List<Reservation> reservations = switch (role) {
            case PATIENT -> reservationRepository.findAllByPatientIdWithDetails(
                    exigerPatient(utilisateurConnecte).getId());
            case PHARMACIEN, ASSISTANT -> {
                exigerPermissionAssistantSiNecessaire(utilisateurConnecte, PermissionAssistant.RESERVATIONS);
                yield reservationRepository.findAllByPharmacieIdWithDetails(
                        resoudrePharmacieId(utilisateurConnecte));
            }
            // L'admin voit toutes les réservations du système sans restriction de scope.
            case ADMIN -> reservationRepository.findAllWithDetails();
            default -> throw new UnauthorizedException(
                    "Ce rôle n'est pas autorisé à lister les réservations.");
        };

        return reservations.stream()
                .map(reservationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne une réservation par identifiant selon la portée de l'utilisateur connecté.
    public ReservationResponse getReservationById(String reservationId) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Long idParse = parseIdentifiant(reservationId, "reservationId");

        Reservation reservation = trouverReservationAccessible(idParse, utilisateurConnecte, reservationId);
        return reservationMapper.toResponse(reservation);
    }

    @Override
    @Transactional
    // Met à jour le statut d'une réservation selon les règles métier et le rôle de l'utilisateur.
    public ReservationResponse updateStatutReservation(
            String reservationId,
            MettreAJourStatutReservationRequest request
    ) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Long idParse = parseIdentifiant(reservationId, "reservationId");

        Reservation reservation = trouverReservationAccessible(idParse, utilisateurConnecte, reservationId);
        StatutReservation nouveauStatut = StatutReservation.fromApiValue(request.getStatus());

        // 1. Vérifie que la transition est autorisée pour ce rôle depuis le statut courant.
        validerTransition(utilisateurConnecte.getRole(), reservation, nouveauStatut);

        // 2. Applique les champs métier liés au statut (confirmedAt, refusalReason).
        appliquerChampsMetier(reservation, nouveauStatut, request.getRefusalReason());

        // 3. Applique le nouveau statut et persiste.
        reservation.setStatus(nouveauStatut);
        Reservation reservationMiseAJour = reservationRepository.save(reservation);

        // 4. Notifie le patient.
        creerNotification(
                reservationMiseAJour.getPatient(),
                reservationMiseAJour.getId(),
                construireTitreNotification(nouveauStatut),
                construireMessageNotification(reservationMiseAJour, nouveauStatut)
        );

        return reservationMapper.toResponse(reservationMiseAJour);
    }

    // -------------------------------------------------------------------------
    // Validation des transitions de statut (RESA-04)
    // -------------------------------------------------------------------------

    /**
     * Point d'entrée de validation : délègue selon le rôle de l'utilisateur connecté.
     * La logique des transitions légales est portée par l'enum StatutReservation.
     */
    private void validerTransition(Role role, Reservation reservation, StatutReservation nouveauStatut) {
        if (role == Role.PATIENT) {
            validerTransitionPatient(reservation, nouveauStatut);
            return;
        }
        if (role == Role.PHARMACIEN || role == Role.ASSISTANT || role == Role.ADMIN) {
            // L'admin applique les mêmes règles de transition que le pharmacien.
            validerTransitionStaff(reservation, nouveauStatut);
            return;
        }
        throw new UnauthorizedException(
                "Ce rôle n'est pas autorisé à modifier le statut d'une réservation.");
    }

    /**
     * Valide la transition demandée par le patient.
     * Délègue à StatutReservation.peutTransitionnerVersPatient() qui contient la matrice.
     * Exemple de refus : tenter d'annuler une réservation déjà REFUSED ou RETRIEVED.
     */
    private void validerTransitionPatient(Reservation reservation, StatutReservation nouveauStatut) {
        if (!reservation.getStatus().peutTransitionnerVersPatient(nouveauStatut)) {
            throw new BadRequestException(
                    "Impossible de passer au statut '" + nouveauStatut.toApiValue()
                    + "' depuis '" + reservation.getStatus().toApiValue() + "'."
            );
        }
    }

    /**
     * Valide la transition demandée par le personnel pharmacie.
     * Délègue à StatutReservation.peutTransitionnerVersStaff() qui contient la matrice.
     * Exemple de refus : tenter de confirmer une réservation déjà REFUSED.
     */
    private void validerTransitionStaff(Reservation reservation, StatutReservation nouveauStatut) {
        if (!reservation.getStatus().peutTransitionnerVersStaff(nouveauStatut)) {
            throw new BadRequestException(
                    "La transition de '" + reservation.getStatus().toApiValue()
                    + "' vers '" + nouveauStatut.toApiValue() + "' n'est pas autorisée."
            );
        }
    }

    // -------------------------------------------------------------------------
    // Logique métier de mise à jour de statut (RESA-03)
    // -------------------------------------------------------------------------

    /**
     * Applique les champs métier sur la réservation selon le statut entrant.
     *
     * - CONFIRMED  → enregistre la date de confirmation.
     * - REFUSED    → valide et enregistre le motif de refus (obligatoire).
     * - RETRIEVED  → confirmedAt est conservé tel quel, rien à modifier.
     * - CANCELLED / EXPIRED → aucun champ supplémentaire.
     */
    private void appliquerChampsMetier(
            Reservation reservation,
            StatutReservation nouveauStatut,
            String motifRefus
    ) {
        switch (nouveauStatut) {
            case CONFIRMED -> {
                LocalDateTime maintenant = LocalDateTime.now();
                reservation.setConfirmedAt(maintenant);
                // Expiration calculee depuis la confirmation (pas la creation) : le patient a 24h pour venir.
                reservation.setExpiresAt(maintenant.plusHours(24));
            }

            case REFUSED -> {
                String motifNormalise = normaliserVersNull(motifRefus);
                if (motifNormalise == null) {
                    throw new BadRequestException(
                            "refusalReason est obligatoire lorsque le statut est 'refused'.");
                }
                reservation.setRefusalReason(motifNormalise);
            }

            // RETRIEVED : confirmedAt reste intact — la date de confirmation initiale est conservée.
            // CANCELLED, EXPIRED : aucun champ métier supplémentaire à renseigner.
            default -> { /* rien à faire */ }
        }
    }

    // -------------------------------------------------------------------------
    // Notifications
    // -------------------------------------------------------------------------

    // Retourne un titre de notification lisible selon le statut appliqué.
    private String construireTitreNotification(StatutReservation statut) {
        return switch (statut) {
            case CONFIRMED -> "Réservation confirmée";
            case REFUSED   -> "Réservation refusée";
            case RETRIEVED -> "Médicaments récupérés";
            case EXPIRED   -> "Réservation expirée";
            case CANCELLED -> "Réservation annulée";
            default        -> "Statut de réservation mis à jour";
        };
    }

    // Construit le message de notification patient selon le statut — inclut le motif si REFUSED.
    private String construireMessageNotification(Reservation reservation, StatutReservation statut) {
        Long id = reservation.getId();
        return switch (statut) {
            case CONFIRMED -> "Votre réservation #" + id + " a été confirmée par la pharmacie.";
            case REFUSED   -> {
                String motif = reservation.getRefusalReason();
                String base  = "Votre réservation #" + id + " a été refusée par la pharmacie.";
                yield (motif != null && !motif.isBlank()) ? base + " Motif : " + motif : base;
            }
            case RETRIEVED -> "Vous avez récupéré vos médicaments pour la réservation #" + id + ".";
            case EXPIRED   -> "Votre réservation #" + id + " a expiré.";
            case CANCELLED -> "Votre réservation #" + id + " a été annulée.";
            default        -> "Le statut de votre réservation #" + id + " a été mis à jour.";
        };
    }

    // -------------------------------------------------------------------------
    // Helpers partagés
    // -------------------------------------------------------------------------

    // Trouve une réservation accessible selon la portée du rôle connecté.
    private Reservation trouverReservationAccessible(
            Long reservationId,
            Utilisateur utilisateurConnecte,
            String idBrut
    ) {
        Role role = utilisateurConnecte.getRole();

        return switch (role) {
            case PATIENT -> reservationRepository
                    .findByIdAndPatientIdWithDetails(
                            reservationId, exigerPatient(utilisateurConnecte).getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Réservation introuvable : " + idBrut));

            case PHARMACIEN, ASSISTANT -> {
                exigerPermissionAssistantSiNecessaire(utilisateurConnecte, PermissionAssistant.RESERVATIONS);
                yield reservationRepository
                        .findByIdAndPharmacieIdWithDetails(
                                reservationId, resoudrePharmacieId(utilisateurConnecte))
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Réservation introuvable : " + idBrut));
            }

            // L'admin accède à n'importe quelle réservation sans restriction de scope.
            case ADMIN -> reservationRepository
                    .findByIdWithDetails(reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Réservation introuvable : " + idBrut));

            default -> throw new UnauthorizedException(
                    "Ce rôle n'est pas autorisé à accéder aux détails d'une réservation.");
        };
    }

    // Vérifie que l'utilisateur est bien un patient et retourne l'instance typée.
    private Patient exigerPatient(Utilisateur utilisateurConnecte) {
        if (utilisateurConnecte.getRole() != Role.PATIENT
                || !(utilisateurConnecte instanceof Patient patient)) {
            throw new UnauthorizedException("Seul un patient peut effectuer cette opération.");
        }
        return patient;
    }

    // Résout l'identifiant de la pharmacie depuis le compte d'un employé connecté.
    private Long resoudrePharmacieId(Utilisateur utilisateurConnecte) {
        if (!(utilisateurConnecte instanceof EmployePharmacie employe)
                || employe.getPharmacie() == null
                || employe.getPharmacie().getId() == null) {
            throw new UnauthorizedException(
                    "Un compte lié à une pharmacie est requis pour cette opération.");
        }
        return employe.getPharmacie().getId();
    }

    // Exige la permission assistant avant toute action pharmacie si l'utilisateur est assistant.
    private void exigerPermissionAssistantSiNecessaire(
            Utilisateur utilisateurConnecte,
            PermissionAssistant permission
    ) {
        if (!(utilisateurConnecte instanceof Assistant assistant)
                || assistant.getPermissions().contains(permission)) {
            return;
        }
        throw new UnauthorizedException(
                "La permission assistant est requise pour la gestion des réservations.");
    }

    // Valide la cohérence hasOrdonnance / ordonnanceImageUrl à la création.
    private void validerPayloadOrdonnance(boolean hasOrdonnance, String ordonnanceImageUrl) {
        if (hasOrdonnance && ordonnanceImageUrl == null) {
            throw new BadRequestException(
                    "ordonnanceImageUrl est obligatoire lorsque hasOrdonnance=true.");
        }
        if (!hasOrdonnance && ordonnanceImageUrl != null) {
            throw new BadRequestException(
                    "ordonnanceImageUrl doit être absent lorsque hasOrdonnance=false.");
        }
    }

    // Analyse et valide un identifiant numérique passé en tant que chaîne.
    private Long parseIdentifiant(String valeur, String nomChamp) {
        if (valeur == null || valeur.isBlank()) {
            throw new BadRequestException(nomChamp + " est obligatoire.");
        }
        try {
            return Long.valueOf(valeur.trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException(nomChamp + " doit être un identifiant numérique valide.");
        }
    }

    // Convertit une chaîne vide ou ne contenant que des espaces en null.
    private String normaliserVersNull(String valeur) {
        if (valeur == null) return null;
        String trimmed = valeur.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    // Persiste une notification patient liée à un événement de réservation.
    private void creerNotification(Patient patient, Long reservationId, String titre, String message) {
        NotificationPatient notification = new NotificationPatient();
        notification.setPatient(patient);
        notification.setType(TypeNotification.RESERVATION);
        notification.setTitle(titre);
        notification.setMessage(message);
        notification.setRead(false);
        notification.setReservationId(reservationId);
        notificationRepository.save(notification);
    }
}