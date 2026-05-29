package pharmalink.app.features.reservations.service;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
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
import pharmalink.app.features.notifications.service.PatientNotificationWriter;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.domain.ordonnances.model.StatutOrdonnance;
import pharmalink.app.domain.ordonnances.repository.OrdonnanceRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.reservations.model.LigneReservation;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.StatutReservation;
import pharmalink.app.domain.reservations.repository.ReservationRepository;
import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.notifications.service.NotificationPharmacieService;
import pharmalink.app.features.reservations.dto.CreerReservationMedicamentRequest;
import pharmalink.app.features.reservations.dto.CreerReservationRequest;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.mapper.ReservationMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implemente le cycle de vie des reservations avec impact stock.
public class ReservationServiceImpl implements ReservationService {
    private static final DateTimeFormatter DATE_HEURE_NOTIFICATION =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH);


    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    private final NotificationPharmacieRepository notificationPharmacieRepository;
    private final ReservationRepository reservationRepository;
    private final PharmacieRepository pharmacieRepository;
    private final MedicamentRepository medicationRepository;
    private final StockRepository stockRepository;
    private final OrdonnanceRepository ordonnanceRepository;
    private final ReservationMapper reservationMapper;
    private final CurrentUserService currentUserService;
    private final NotificationPatientRepository notificationRepository;
    private final NotificationPharmacieService notificationPharmacieService;
    private final PatientNotificationWriter patientNotificationWriter;

    private static final EnumSet<TypeNotificationPharmacie> RESERVATION_NOTIFICATION_TYPES = EnumSet.of(
            TypeNotificationPharmacie.RESERVATION_EN_ATTENTE,
            TypeNotificationPharmacie.RESERVATION_CONFIRMEE,
            TypeNotificationPharmacie.RESERVATION_EXPIREE,
            TypeNotificationPharmacie.RESERVATION_ANNULEE
    );

    @Override
    @Transactional
    // Cree une reservation pour le patient authentifie.
    public ReservationResponse createReservation(CreerReservationRequest request) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Patient patient = exigerPatient(utilisateurConnecte);

        Long pharmacieId = parseIdentifiant(request.getPharmacyId(), "pharmacyId");
        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable avec l identifiant : " + request.getPharmacyId()));

        Reservation reservation = new Reservation();
        reservation.setPatient(patient);
        reservation.setPharmacie(pharmacie);
        boolean hasOrdonnance = Boolean.TRUE.equals(request.getHasOrdonnance());
        reservation.setHasOrdonnance(hasOrdonnance);
        reservation.setStatus(StatutReservation.PENDING);

        String ordonnanceId = normaliserVersNull(request.getOrdonnanceId());
        String ordonnanceImageUrl = normaliserVersNull(request.getOrdonnanceImageUrl());
        validerPayloadOrdonnance(hasOrdonnance, ordonnanceId, ordonnanceImageUrl);

        for (CreerReservationMedicamentRequest medicamentRequest : request.getMedicaments()) {
            Long medicamentId = parseIdentifiant(
                    medicamentRequest.getMedicamentId(), "medications[].medicationId");
            Medicament medicament = medicationRepository.findById(medicamentId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Medicament introuvable avec l identifiant : " + medicamentRequest.getMedicamentId()));

            LigneReservation ligne = new LigneReservation();
            ligne.setMedicament(medicament);
            ligne.setQuantity(medicamentRequest.getQuantity());
            reservation.addItem(ligne);
        }

        if (hasOrdonnance) {
            if (ordonnanceId != null) {
                lierOrdonnanceExistante(reservation, patient, ordonnanceId);
            } else {
                creerOrdonnanceDepuisImageUrl(reservation, patient, ordonnanceImageUrl);
            }
        }

        Reservation reservationSauvegardee = reservationRepository.save(reservation);

        notifierPharmacie(
                reservationSauvegardee,
                TypeNotificationPharmacie.RESERVATION_EN_ATTENTE,
                "Nouvelle réservation en attente",
                construireMessageReservationEnAttentePharmacie(reservationSauvegardee)
        );

        return reservationMapper.toResponse(reservationSauvegardee);
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne les reservations visibles pour l utilisateur authentifie.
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
            case ADMIN -> reservationRepository.findAllWithDetails();
            default -> throw new UnauthorizedException(
                    "Ce role n est pas autorise a lister les reservations.");
        };

        return reservations.stream()
                .map(reservationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne une reservation par identifiant selon le scope utilisateur.
    public ReservationResponse getReservationById(String reservationId) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Long idParse = parseIdentifiant(reservationId, "reservationId");

        Reservation reservation = trouverReservationAccessible(idParse, utilisateurConnecte, reservationId);
        return reservationMapper.toResponse(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationOrdonnanceContent getOrdonnanceImage(String reservationId) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Long idParse = parseIdentifiant(reservationId, "reservationId");
        Reservation reservation = trouverReservationAccessible(idParse, utilisateurConnecte, reservationId);

        if (reservation.getOrdonnance() == null || reservation.getOrdonnance().getImageUrl() == null) {
            throw new ResourceNotFoundException("Aucune ordonnance n'est disponible pour cette reservation.");
        }

        Path ordonnancePath = resolveOrdonnancePath(reservation.getOrdonnance().getImageUrl());

        if (Files.notExists(ordonnancePath) || !Files.isRegularFile(ordonnancePath)) {
            throw new ResourceNotFoundException("Le fichier d'ordonnance est introuvable.");
        }

        return new ReservationOrdonnanceContent(
                buildOrdonnanceResource(ordonnancePath),
                detectOrdonnanceMediaType(ordonnancePath),
                buildOrdonnanceFileName(reservation.getId(), ordonnancePath)
        );
    }

    @Override
    @Transactional
    // Met a jour le statut d une reservation avec impact stock.
    public ReservationResponse updateStatutReservation(
            String reservationId,
            MettreAJourStatutReservationRequest request
    ) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();
        Long idParse = parseIdentifiant(reservationId, "reservationId");

        Reservation reservation = trouverReservationAccessiblePourMiseAJour(idParse, utilisateurConnecte, reservationId);
        StatutReservation ancienStatut = reservation.getStatus();
        StatutReservation nouveauStatut = StatutReservation.fromApiValue(request.getStatus());

        validerTransition(utilisateurConnecte.getRole(), reservation, nouveauStatut);
        appliquerChampsMetier(reservation, nouveauStatut, request.getRefusalReason());
        appliquerImpactStock(reservation, ancienStatut, nouveauStatut);

        reservation.setStatus(nouveauStatut);
        Reservation reservationMiseAJour = reservationRepository.save(reservation);

        if (utilisateurConnecte.getRole() != Role.PATIENT) {
            patientNotificationWriter.createReservationNotification(
                    reservationMiseAJour.getPatient(),
                    reservationMiseAJour.getId(),
                    construireTitreNotification(nouveauStatut),
                    construireMessageNotification(reservationMiseAJour, nouveauStatut)
            );
        }

        if (nouveauStatut == StatutReservation.CANCELLED
                && utilisateurConnecte.getRole() == Role.PATIENT) {
            notifierPharmacie(
                    reservationMiseAJour,
                    TypeNotificationPharmacie.RESERVATION_ANNULEE,
                    "Réservation annulée",
                    "La réservation #" + reservationMiseAJour.getId()
                            + " a été annulée par le patient. Le stock réservé est de nouveau disponible."
            );
        }

        if (nouveauStatut == StatutReservation.EXPIRED) {
            notifierPharmacie(
                    reservationMiseAJour,
                    TypeNotificationPharmacie.RESERVATION_EXPIREE,
                    "Réservation expirée",
                    "La réservation #" + reservationMiseAJour.getId()
                            + " a expiré sans retrait du patient. Le stock concerné est de nouveau disponible."
            );
        }
        return reservationMapper.toResponse(reservationMiseAJour);
    }

    @Override
    @Transactional
    // Expire automatiquement les reservations confirmees arrivees a echeance.
    public int expireConfirmedReservationsAutomatically() {
        List<Long> reservationIds = reservationRepository.findIdsByStatusAndExpiresAtLessThanEqual(
                StatutReservation.CONFIRMED,
                LocalDateTime.now()
        );

        int expiredCount = 0;

        for (Long reservationId : reservationIds) {
            if (expirerReservationConfirmee(reservationId)) {
                expiredCount++;
            }
        }

        return expiredCount;
    }

    // Lie une ordonnance deja creee a la reservation courante.
    private void lierOrdonnanceExistante(Reservation reservation, Patient patient, String ordonnanceId) {
        Long parsedOrdonnanceId = parseIdentifiant(ordonnanceId, "ordonnanceId");

        Ordonnance ordonnance = ordonnanceRepository
                .findByIdAndPatientIdWithDetails(parsedOrdonnanceId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ordonnance introuvable avec l identifiant : " + ordonnanceId));

        if (ordonnance.getReservation() != null) {
            throw new BadRequestException("Cette ordonnance est deja liee a une reservation.");
        }

        ordonnance.setReservation(reservation);
        reservation.setOrdonnance(ordonnance);
    }

    // Cree une ordonnance temporaire a partir d une image pour compatibilite.
    private void creerOrdonnanceDepuisImageUrl(Reservation reservation, Patient patient, String ordonnanceImageUrl) {
        Ordonnance ordonnance = new Ordonnance();
        ordonnance.setPatient(patient);
        ordonnance.setImageUrl(ordonnanceImageUrl);
        ordonnance.setStatus(StatutOrdonnance.UPLOADED);
        ordonnance.setReservation(reservation);
        reservation.setOrdonnance(ordonnance);
    }

    // Valide une transition selon le role.
    private void validerTransition(Role role, Reservation reservation, StatutReservation nouveauStatut) {
        if (role == Role.PATIENT) {
            validerTransitionPatient(reservation, nouveauStatut);
            return;
        }
        if (role == Role.ADMIN) {
            validerTransitionAdmin(reservation, nouveauStatut);
            return;
        }
        if (role == Role.PHARMACIEN || role == Role.ASSISTANT || role == Role.ADMIN) {
            validerTransitionStaff(reservation, nouveauStatut);
            return;
        }
        throw new UnauthorizedException(
                "Ce role n est pas autorise a modifier le statut d une reservation.");
    }

    private void validerTransitionPatient(Reservation reservation, StatutReservation nouveauStatut) {
        if (!reservation.getStatus().peutTransitionnerVersPatient(nouveauStatut)) {
            throw new BadRequestException(
                    "Impossible de passer au statut '" + nouveauStatut.toApiValue()
                    + "' depuis '" + reservation.getStatus().toApiValue() + "'."
            );
        }
    }

    private void validerTransitionAdmin(Reservation reservation, StatutReservation nouveauStatut) {
        if (!reservation.getStatus().peutTransitionnerVersAdmin(nouveauStatut)) {
            throw new BadRequestException(
                    "La reservation est deja au statut '" + nouveauStatut.toApiValue() + "'."
            );
        }
    }

    private void validerTransitionStaff(Reservation reservation, StatutReservation nouveauStatut) {
        if (!reservation.getStatus().peutTransitionnerVersStaff(nouveauStatut)) {
            throw new BadRequestException(
                    "La transition de '" + reservation.getStatus().toApiValue()
                    + "' vers '" + nouveauStatut.toApiValue() + "' n est pas autorisee."
            );
        }
    }

    private void appliquerChampsMetier(
            Reservation reservation,
            StatutReservation nouveauStatut,
            String motifRefus
    ) {
        switch (nouveauStatut) {
            case PENDING -> {
                reservation.setConfirmedAt(null);
                reservation.setExpiresAt(null);
                reservation.setRefusalReason(null);
            }
            case CONFIRMED -> {
                LocalDateTime maintenant = LocalDateTime.now();
                reservation.setConfirmedAt(maintenant);
                reservation.setExpiresAt(maintenant.plusHours(24));
                reservation.setRefusalReason(null);
            }
            case REFUSED -> {
                String motifNormalise = normaliserVersNull(motifRefus);
                if (motifNormalise == null) {
                    throw new BadRequestException(
                            "refusalReason est obligatoire lorsque le statut est 'refused'.");
                }
                reservation.setRefusalReason(motifNormalise);
            }
            default -> reservation.setRefusalReason(null);
        }
    }

    private void appliquerImpactStock(
            Reservation reservation,
            StatutReservation ancienStatut,
            StatutReservation nouveauStatut
    ) {
        boolean ancienStatutReserveStock = statutReserveStock(ancienStatut);
        boolean nouveauStatutReserveStock = statutReserveStock(nouveauStatut);

        if (!ancienStatutReserveStock && nouveauStatutReserveStock) {
            decrementerStockPourReservation(reservation);
            return;
        }

        if (ancienStatutReserveStock && !nouveauStatutReserveStock) {
            restaurerStockPourReservation(reservation);
        }
    }

    private boolean statutReserveStock(StatutReservation statut) {
        return statut == StatutReservation.CONFIRMED || statut == StatutReservation.RETRIEVED;
    }

    private boolean expirerReservationConfirmee(Long reservationId) {
        Reservation reservation = reservationRepository.findByIdWithDetailsForUpdate(reservationId)
                .orElse(null);

        if (reservation == null) {
            return false;
        }

        if (reservation.getStatus() != StatutReservation.CONFIRMED) {
            return false;
        }

        if (reservation.getExpiresAt() == null || reservation.getExpiresAt().isAfter(LocalDateTime.now())) {
            return false;
        }

        restaurerStockPourReservation(reservation);
        reservation.setStatus(StatutReservation.EXPIRED);

        Reservation reservationExpiree = reservationRepository.save(reservation);

        patientNotificationWriter.createReservationNotification(
                reservationExpiree.getPatient(),
                reservationExpiree.getId(),
                construireTitreNotification(StatutReservation.EXPIRED),
                construireMessageNotification(reservationExpiree, StatutReservation.EXPIRED)
        );

        notifierPharmacie(
                reservationExpiree,
                TypeNotificationPharmacie.RESERVATION_EXPIREE,
                "Réservation expirée",
                "La réservation #" + reservationExpiree.getId()
                        + " a expiré sans retrait du patient. Le stock concerné est de nouveau disponible."
        );

        return true;
    }

    private void decrementerStockPourReservation(Reservation reservation) {
        for (LigneReservation ligne : lignesTrieesParMedicamentId(reservation)) {
            Stock stock = trouverStockPourMiseAJour(reservation, ligne);
            validerQuantiteDisponible(stock, ligne);
            stock.setQuantite(stock.getQuantite() - ligne.getQuantity());
            stockRepository.save(stock);
        }
    }

    private void restaurerStockPourReservation(Reservation reservation) {
        for (LigneReservation ligne : lignesTrieesParMedicamentId(reservation)) {
            Stock stock = trouverStockPourMiseAJour(reservation, ligne);
            stock.setQuantite(stock.getQuantite() + ligne.getQuantity());
            stockRepository.save(stock);
        }
    }

    private List<LigneReservation> lignesTrieesParMedicamentId(Reservation reservation) {
        return reservation.getItems().stream()
                .sorted(Comparator.comparing(ligne -> ligne.getMedicament().getId()))
                .toList();
    }

    private Stock trouverStockPourMiseAJour(Reservation reservation, LigneReservation ligne) {
        Long pharmacieId = reservation.getPharmacie().getId();
        Long medicamentId = ligne.getMedicament().getId();

        return stockRepository.findByPharmacieIdAndMedicamentIdForUpdate(pharmacieId, medicamentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stock introuvable pour le medicament reserve : " + medicamentId));
    }

    private void validerQuantiteDisponible(Stock stock, LigneReservation ligne) {
        if (stock.getQuantite() < ligne.getQuantity()) {
            throw new BadRequestException(
                    "Stock insuffisant pour confirmer le medicament '"
                    + ligne.getMedicament().getNomCommercial() + "'.");
        }
    }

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

    private String construireMessageNotification(Reservation reservation, StatutReservation statut) {
        Long id = reservation.getId();
        String nomPharmacie = reservation.getPharmacie() != null ? reservation.getPharmacie().getNom() : "la pharmacie";
        return switch (statut) {
            case CONFIRMED -> {
                String base = "Votre réservation #" + id + " auprès de " + nomPharmacie
                        + " a été confirmée.";
                yield reservation.getExpiresAt() != null
                        ? base + " Merci de récupérer vos médicaments avant le "
                        + DATE_HEURE_NOTIFICATION.format(reservation.getExpiresAt()) + "."
                        : base + " Vous pouvez maintenant récupérer vos médicaments.";
            }
            case REFUSED -> {
                String motif = reservation.getRefusalReason();
                String base = "Votre réservation #" + id + " auprès de " + nomPharmacie
                        + " a été refusée.";
                yield (motif != null && !motif.isBlank())
                        ? base + " Motif communiqué : " + motif
                        : base + " Consultez le détail pour vérifier les prochaines étapes.";
            }
            case RETRIEVED -> "Votre réservation #" + id + " auprès de " + nomPharmacie
                    + " a été marquée comme récupérée.";
            case EXPIRED -> "Votre réservation #" + id + " auprès de " + nomPharmacie
                    + " a expiré, car elle n'a pas été récupérée à temps.";
            case CANCELLED -> "Votre réservation #" + id + " auprès de " + nomPharmacie
                    + " a bien été annulée.";
            default -> "Le statut de votre réservation #" + id + " a été mis à jour.";
        };
    }

    // Construit un message pharmacie plus explicite pour une nouvelle réservation.
    private String construireMessageReservationEnAttentePharmacie(Reservation reservation) {
        String patientNom = construireNomComplet(
                reservation.getPatient() != null ? reservation.getPatient().getPrenom() : null,
                reservation.getPatient() != null ? reservation.getPatient().getNom() : null
        );
        int nombreMedicaments = reservation.getItems() != null ? reservation.getItems().size() : 0;

        return "La réservation #" + reservation.getId()
                + " de " + patientNom
                + " est en attente de confirmation"
                + (nombreMedicaments > 0 ? " pour " + nombreMedicaments + " médicament(s)." : ".")
                + " Vérifiez la demande et mettez à jour son statut.";
    }

    // Assemble un nom lisible en ignorant les parties absentes.
    private String construireNomComplet(String prenom, String nom) {
        String nomComplet = ((prenom == null ? "" : prenom.trim()) + " "
                + (nom == null ? "" : nom.trim())).trim();
        return nomComplet.isBlank() ? "le patient" : nomComplet;
    }

    private void notifierPharmacie(
            Reservation reservation,
            TypeNotificationPharmacie type,
            String titre,
            String message
    ) {
        notificationPharmacieService.creerNotification(
                reservation.getPharmacie(),
                type,
                titre,
                message,
                null,
                reservation.getId()
        );
    }

    private Reservation trouverReservationAccessible(
            Long reservationId,
            Utilisateur utilisateurConnecte,
            String idBrut
    ) {
        Role role = utilisateurConnecte.getRole();

        return switch (role) {
            case PATIENT -> reservationRepository
                    .findByIdAndPatientIdWithDetails(
                            reservationId,
                            exigerPatient(utilisateurConnecte).getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Reservation introuvable : " + idBrut));

            case PHARMACIEN, ASSISTANT -> {
                exigerPermissionAssistantSiNecessaire(utilisateurConnecte, PermissionAssistant.RESERVATIONS);
                yield reservationRepository
                        .findByIdAndPharmacieIdWithDetails(
                                reservationId,
                                resoudrePharmacieId(utilisateurConnecte))
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Reservation introuvable : " + idBrut));
            }

            case ADMIN -> reservationRepository
                    .findByIdWithDetails(reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Reservation introuvable : " + idBrut));

            default -> throw new UnauthorizedException(
                    "Ce role n est pas autorise a acceder aux details d une reservation.");
        };
    }

    private Reservation trouverReservationAccessiblePourMiseAJour(
            Long reservationId,
            Utilisateur utilisateurConnecte,
            String idBrut
    ) {
        Role role = utilisateurConnecte.getRole();

        return switch (role) {
            case PATIENT -> reservationRepository
                    .findByIdAndPatientIdWithDetailsForUpdate(
                            reservationId,
                            exigerPatient(utilisateurConnecte).getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Reservation introuvable : " + idBrut));

            case PHARMACIEN, ASSISTANT -> {
                exigerPermissionAssistantSiNecessaire(utilisateurConnecte, PermissionAssistant.RESERVATIONS);
                yield reservationRepository
                        .findByIdAndPharmacieIdWithDetailsForUpdate(
                                reservationId,
                                resoudrePharmacieId(utilisateurConnecte))
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Reservation introuvable : " + idBrut));
            }

            case ADMIN -> reservationRepository
                    .findByIdWithDetailsForUpdate(reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Reservation introuvable : " + idBrut));

            default -> throw new UnauthorizedException(
                    "Ce role n est pas autorise a modifier cette reservation.");
        };
    }

    private Patient exigerPatient(Utilisateur utilisateurConnecte) {
        if (utilisateurConnecte.getRole() != Role.PATIENT
                || !(utilisateurConnecte instanceof Patient patient)) {
            throw new UnauthorizedException("Seul un patient peut effectuer cette operation.");
        }
        return patient;
    }

    private Long resoudrePharmacieId(Utilisateur utilisateurConnecte) {
        if (!(utilisateurConnecte instanceof EmployePharmacie employe)
                || employe.getPharmacie() == null
                || employe.getPharmacie().getId() == null) {
            throw new UnauthorizedException(
                    "Un compte lie a une pharmacie est requis pour cette operation.");
        }
        return employe.getPharmacie().getId();
    }

    private void exigerPermissionAssistantSiNecessaire(
            Utilisateur utilisateurConnecte,
            PermissionAssistant permission
    ) {
        if (!(utilisateurConnecte instanceof Assistant assistant)
                || assistant.getPermissions().contains(permission)) {
            return;
        }
        throw new UnauthorizedException(
                "La permission assistant est requise pour la gestion des reservations.");
    }

    private void validerPayloadOrdonnance(boolean hasOrdonnance, String ordonnanceId, String ordonnanceImageUrl) {
        if (hasOrdonnance && ordonnanceId == null && ordonnanceImageUrl == null) {
            throw new BadRequestException(
                    "ordonnanceId ou ordonnanceImageUrl est obligatoire lorsque hasOrdonnance=true.");
        }
        if (!hasOrdonnance && (ordonnanceId != null || ordonnanceImageUrl != null)) {
            throw new BadRequestException(
                    "ordonnanceId et ordonnanceImageUrl doivent etre absents lorsque hasOrdonnance=false.");
        }
    }

    private Long parseIdentifiant(String valeur, String nomChamp) {
        if (valeur == null || valeur.isBlank()) {
            throw new BadRequestException(nomChamp + " est obligatoire.");
        }
        try {
            return Long.valueOf(valeur.trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException(nomChamp + " doit etre un identifiant numerique valide.");
        }
    }

    private String normaliserVersNull(String valeur) {
        if (valeur == null) {
            return null;
        }
        String trimmed = valeur.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Path resolveOrdonnancePath(String storedImageUrl) {
        if (storedImageUrl == null || storedImageUrl.isBlank()) {
            throw new ResourceNotFoundException("Aucune ordonnance n'est disponible pour cette reservation.");
        }

        String normalized = storedImageUrl.trim().replace("\\", "/");

        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            throw new BadRequestException("Les ordonnances distantes ne sont pas supportees par cet endpoint.");
        }

        if (normalized.startsWith("/uploads/")) {
            normalized = normalized.substring("/uploads/".length());
        } else if (normalized.startsWith("uploads/")) {
            normalized = normalized.substring("uploads/".length());
        } else if (normalized.startsWith("storage/")) {
            normalized = normalized.substring("storage/".length());
        }

        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path ordonnancesRoot = uploadRoot.resolve("ordonnances").normalize();
        Path ordonnancePath = uploadRoot.resolve(normalized).normalize();

        if (!ordonnancePath.startsWith(ordonnancesRoot)) {
            throw new BadRequestException("Chemin d'ordonnance invalide.");
        }

        return ordonnancePath;
    }

    private Resource buildOrdonnanceResource(Path ordonnancePath) {
        try {
            Resource resource = new UrlResource(ordonnancePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Le fichier d'ordonnance est introuvable.");
            }

            return resource;
        } catch (MalformedURLException exception) {
            throw new BadRequestException("Chemin d'ordonnance invalide.");
        }
    }

    private MediaType detectOrdonnanceMediaType(Path ordonnancePath) {
        try {
            String contentType = Files.probeContentType(ordonnancePath);

            if (contentType != null && !contentType.isBlank()) {
                return MediaType.parseMediaType(contentType);
            }
        } catch (IOException ignored) {
        }

        String fileName = ordonnancePath.getFileName().toString().toLowerCase();

        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }

        if (fileName.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }

        if (fileName.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }

        return MediaType.IMAGE_JPEG;
    }

    private String buildOrdonnanceFileName(Long reservationId, Path ordonnancePath) {
        String fileName = ordonnancePath.getFileName().toString();
        int extensionIndex = fileName.lastIndexOf('.');
        String extension = extensionIndex >= 0 ? fileName.substring(extensionIndex).toLowerCase() : ".jpg";

        return "reservation-" + reservationId + "-ordonnance" + extension;
    }

    @Override
    @Transactional
    public void deleteReservation(String reservationId) {
        Utilisateur utilisateurConnecte = currentUserService.getAuthenticatedUser();

        if (utilisateurConnecte.getRole() == Role.PATIENT) {
            throw new UnauthorizedException(
                    "Un patient ne peut pas supprimer une reservation depuis cet endpoint.");
        }

        if (utilisateurConnecte.getRole() == Role.ASSISTANT) {
            exigerPermissionAssistantSiNecessaire(utilisateurConnecte, PermissionAssistant.RESERVATIONS);
        }

        Long idParse = parseIdentifiant(reservationId, "reservationId");
        Reservation reservation = trouverReservationAccessiblePourMiseAJour(idParse, utilisateurConnecte, reservationId);
        restaurerStockAvantSuppressionSiNecessaire(reservation);

        notificationRepository.deleteByReservationId(reservation.getId());

        notificationPharmacieRepository.deleteByPharmacieIdAndReferenceIdAndTypeIn(
                reservation.getPharmacie().getId(),
                reservation.getId(),
                RESERVATION_NOTIFICATION_TYPES
        );

        reservationRepository.delete(reservation);
    }

    private void restaurerStockAvantSuppressionSiNecessaire(Reservation reservation) {
        if (reservation.getStatus() == StatutReservation.CONFIRMED) {
            restaurerStockPourReservation(reservation);
        }
    }
}
