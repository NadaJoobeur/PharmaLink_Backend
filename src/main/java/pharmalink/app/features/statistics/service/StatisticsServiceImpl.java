package pharmalink.app.features.statistics.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.comptes.model.AccountDisplayStatus;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.reclamations.model.Reclamation;
import pharmalink.app.domain.reclamations.model.RoleSourceReclamation;
import pharmalink.app.domain.reclamations.model.StatutReclamation;
import pharmalink.app.domain.reclamations.model.TypeReclamation;
import pharmalink.app.domain.reclamations.repository.ReclamationRepository;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.StatutReservation;
import pharmalink.app.domain.reservations.repository.LigneReservationRepository;
import pharmalink.app.domain.reservations.repository.ReservationRepository;
import pharmalink.app.features.statistics.dto.BiCityCoverageResponse;
import pharmalink.app.features.statistics.dto.BiPharmacyFunnelResponse;
import pharmalink.app.features.statistics.dto.BiPharmacyFunnelStepResponse;
import pharmalink.app.features.statistics.dto.BiPharmacySignalsResponse;
import pharmalink.app.features.statistics.dto.BiReclamationCellResponse;
import pharmalink.app.features.statistics.dto.BiReclamationOverviewResponse;
import pharmalink.app.features.statistics.dto.BiReclamationStatusTotalResponse;
import pharmalink.app.features.statistics.dto.BiReclamationTopTypeResponse;
import pharmalink.app.features.statistics.dto.BiReservationFlowResponse;
import pharmalink.app.features.statistics.dto.BiReservationStatusBarResponse;
import pharmalink.app.features.statistics.dto.BiTerritorialCoverageResponse;
import pharmalink.app.features.statistics.dto.BiTopMedicamentResponse;
import pharmalink.app.features.statistics.dto.BiUserActivityResponse;
import pharmalink.app.features.statistics.dto.BiUserActivityRowResponse;
import pharmalink.app.shared.accounts.AccountDisplayStatusResolver;
import pharmalink.app.features.statistics.dto.BiHeaderKpisResponse;
import pharmalink.app.features.statistics.mapper.StatisticsMapper;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsServiceImpl implements StatisticsService {

    private final LigneReservationRepository ligneReservationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PharmacieRepository pharmacieRepository;
    private final ReservationRepository reservationRepository;
    private final ReclamationRepository reclamationRepository;
    private final AccountDisplayStatusResolver accountDisplayStatusResolver;
    private final StatisticsMapper statisticsMapper;

    @Override
    public List<BiTopMedicamentResponse> getTopMedications(int limit) {
        List<Object[]> rows = ligneReservationRepository.findTopMedicaments(
            StatutReservation.RETRIEVED,
            PageRequest.of(0, limit)
        );

        return rows.stream()
            .map(statisticsMapper::toTopMedicamentResponse)
            .toList();
    }

    @Override
    public BiUserActivityResponse getUserActivity() {
        List<Utilisateur> users = utilisateurRepository.findAll();

        List<Role> orderedRoles = List.of(
            Role.PHARMACIEN,
            Role.ASSISTANT,
            Role.PATIENT,
            Role.ADMIN
        );

        List<BiUserActivityRowResponse> rows = orderedRoles.stream()
            .map(role -> buildUserActivityRow(users, role))
            .toList();

        long grandTotal = rows.stream().mapToLong(BiUserActivityRowResponse::total).sum();
        long grandActive = rows.stream().mapToLong(BiUserActivityRowResponse::active).sum();

        return new BiUserActivityResponse(
            rows,
            grandTotal,
            grandActive,
            percent(grandActive, grandTotal)
        );
    }

    @Override
    public BiTerritorialCoverageResponse getTerritorialCoverage() {
        List<Pharmacie> pharmacies = pharmacieRepository.findAll();
        List<Reservation> reservations = reservationRepository.findAllWithDetails();

        Map<String, CityAccumulator> cityMap = new HashMap<>();

        for (Pharmacie pharmacie : pharmacies) {
            String city = normalizeCity(pharmacie.getVille());
            CityAccumulator slot = cityMap.computeIfAbsent(city, ignored -> new CityAccumulator());
            slot.pharmacyTotal++;
            if (pharmacie.getStatut() == StatutPharmacie.ACTIVE) {
                slot.pharmacyActive++;
            }
        }

        for (Reservation reservation : reservations) {
            String city = normalizeCity(
                reservation.getPharmacie() == null ? null : reservation.getPharmacie().getVille()
            );
            CityAccumulator slot = cityMap.computeIfAbsent(city, ignored -> new CityAccumulator());
            slot.reservationCount++;
            if (reservation.getStatus() == StatutReservation.RETRIEVED) {
                slot.retrievedCount++;
            }
        }

        List<BiCityCoverageResponse> cities = cityMap.entrySet().stream()
            .map(entry -> new BiCityCoverageResponse(
                entry.getKey(),
                entry.getValue().pharmacyTotal,
                entry.getValue().pharmacyActive,
                entry.getValue().reservationCount,
                percent(entry.getValue().retrievedCount, entry.getValue().reservationCount)
            ))
            .sorted((left, right) -> {
                int byReservations = Long.compare(right.reservationCount(), left.reservationCount());
                if (byReservations != 0) {
                    return byReservations;
                }
                return Long.compare(right.pharmacyTotal(), left.pharmacyTotal());
            })
            .toList();

        long maxReservations = cities.stream()
            .mapToLong(BiCityCoverageResponse::reservationCount)
            .max()
            .orElse(0L);

        long underTension = cities.stream()
            .filter(city -> city.reservationCount() > 0 && city.completionRate() < 50)
            .count();

        return new BiTerritorialCoverageResponse(
            cities,
            maxReservations,
            cities.size(),
            underTension
        );
    }

    @Override
    public BiReclamationOverviewResponse getReclamationOverview() {
        List<Reclamation> reclamations = reclamationRepository.findAllByOrderByCreatedAtDesc();

        long total = reclamations.size();
        long resolved = reclamations.stream()
            .filter(reclamation -> reclamation.getStatus() == StatutReclamation.RESOLVED)
            .count();
        long active = reclamations.stream()
            .filter(reclamation ->
                reclamation.getStatus() == StatutReclamation.OPEN
                    || reclamation.getStatus() == StatutReclamation.IN_PROGRESS
            )
            .count();

        List<StatutReclamation> orderedStatuses = List.of(
            StatutReclamation.OPEN,
            StatutReclamation.IN_PROGRESS,
            StatutReclamation.RESOLVED
        );

        List<RoleSourceReclamation> orderedRoles = List.of(
            RoleSourceReclamation.PATIENT,
            RoleSourceReclamation.PHARMACIEN,
            RoleSourceReclamation.ASSISTANT
        );

        List<BiReclamationStatusTotalResponse> statusTotals = orderedStatuses.stream()
            .map(status -> new BiReclamationStatusTotalResponse(
                toReclamationStatusKey(status),
                toReclamationStatusLabel(status),
                reclamations.stream().filter(reclamation -> reclamation.getStatus() == status).count()
            ))
            .toList();

        List<BiReclamationCellResponse> matrix = orderedStatuses.stream()
            .flatMap(status -> orderedRoles.stream().map(role -> new BiReclamationCellResponse(
                toReclamationSourceRoleKey(role),
                toReclamationStatusKey(status),
                reclamations.stream()
                    .filter(reclamation -> reclamation.getStatus() == status)
                    .filter(reclamation -> reclamation.getSourceRole() == role)
                    .count()
            )))
            .toList();

        Map<String, Long> typeCounts = new HashMap<>();
        for (Reclamation reclamation : reclamations) {
            String label = toClaimTypeLabel(reclamation);
            typeCounts.put(label, typeCounts.getOrDefault(label, 0L) + 1L);
        }

        List<BiReclamationTopTypeResponse> topTypes = typeCounts.entrySet().stream()
            .map(entry -> new BiReclamationTopTypeResponse(entry.getKey(), entry.getValue()))
            .sorted((left, right) -> Long.compare(right.count(), left.count()))
            .limit(5)
            .toList();

        List<Long> responseHours = reclamations.stream()
            .filter(reclamation -> reclamation.getStatus() == StatutReclamation.RESOLVED)
            .filter(reclamation -> reclamation.getRespondedAt() != null)
            .map(reclamation -> Duration.between(reclamation.getCreatedAt(), reclamation.getRespondedAt()).toHours())
            .toList();

        int avgResponseHours = responseHours.isEmpty()
            ? 0
            : (int) Math.round(responseHours.stream().mapToLong(Long::longValue).average().orElse(0));

        return new BiReclamationOverviewResponse(
            total,
            active,
            resolved,
            percent(resolved, total),
            avgResponseHours,
            statusTotals,
            matrix,
            topTypes
        );
    }

    @Override
    public BiReservationFlowResponse getReservationFlow() {
        List<Reservation> reservations = reservationRepository.findAllWithDetails();

        long total = reservations.size();

        long retrieved = countReservationsByStatus(reservations, StatutReservation.RETRIEVED);
        long confirmed = countReservationsByStatus(reservations, StatutReservation.CONFIRMED);
        long pending = countReservationsByStatus(reservations, StatutReservation.PENDING);
        long expired = countReservationsByStatus(reservations, StatutReservation.EXPIRED);
        long refused = countReservationsByStatus(reservations, StatutReservation.REFUSED);
        long cancelled = countReservationsByStatus(reservations, StatutReservation.CANCELLED);

        List<BiReservationStatusBarResponse> bars = List.of(
            new BiReservationStatusBarResponse("recuperee", "Recuperees", retrieved, percent(retrieved, total), "positive"),
            new BiReservationStatusBarResponse("confirmee", "Confirmees", confirmed, percent(confirmed, total), "positive"),
            new BiReservationStatusBarResponse("en_attente", "En attente", pending, percent(pending, total), "neutral"),
            new BiReservationStatusBarResponse("expiree", "Expirees", expired, percent(expired, total), "warning"),
            new BiReservationStatusBarResponse("refusee", "Refusees", refused, percent(refused, total), "negative"),
            new BiReservationStatusBarResponse("annulee", "Annulees", cancelled, percent(cancelled, total), "negative")
        );

        int confirmationRate = percent(confirmed + retrieved, total);
        int completionRate = percent(retrieved, confirmed + retrieved);
        int expirationRate = percent(expired, total);
        int refusalRate = percent(refused, total);
        int cancellationRate = percent(cancelled, total);

        List<Long> confirmationMinutes = reservations.stream()
            .filter(reservation -> reservation.getConfirmedAt() != null)
            .map(reservation -> Duration.between(reservation.getCreatedAt(), reservation.getConfirmedAt()).toMinutes())
            .toList();

        int avgConfirmationMinutes = confirmationMinutes.isEmpty()
            ? 0
            : (int) Math.round(confirmationMinutes.stream().mapToLong(Long::longValue).average().orElse(0));

        return new BiReservationFlowResponse(
            bars,
            total,
            confirmationRate,
            completionRate,
            expirationRate,
            refusalRate,
            cancellationRate,
            avgConfirmationMinutes
        );
    }

    @Override
    public BiPharmacyFunnelResponse getPharmacyFunnel() {
        List<Pharmacie> pharmacies = pharmacieRepository.findAll();
        long total = pharmacies.size();

        List<BiPharmacyFunnelStepResponse> steps = List.of(
            buildPharmacyStep(pharmacies, total, StatutPharmacie.EN_ATTENTE, "EN_ATTENTE", "En attente"),
            buildPharmacyStep(pharmacies, total, StatutPharmacie.APPROUVEE, "APPROUVEE", "Approuvee"),
            buildPharmacyStep(pharmacies, total, StatutPharmacie.ACTIVE, "ACTIVE", "Active"),
            buildPharmacyStep(pharmacies, total, StatutPharmacie.REFUSEE, "REFUSEE", "Refusee"),
            buildPharmacyStep(pharmacies, total, StatutPharmacie.SUSPENDUE, "SUSPENDUE", "Suspendue")
        );

        LocalDateTime now = LocalDateTime.now();

        List<Pharmacie> enAttente = pharmacies.stream()
            .filter(pharmacie -> pharmacie.getStatut() == StatutPharmacie.EN_ATTENTE)
            .toList();

        long attenteEnRetard = enAttente.stream()
            .filter(pharmacie -> pharmacie.getDateCreation() != null)
            .map(pharmacie -> ChronoUnit.DAYS.between(pharmacie.getDateCreation(), now))
            .filter(days -> days > 7)
            .count();

        long maxWaitingDays = enAttente.stream()
            .filter(pharmacie -> pharmacie.getDateCreation() != null)
            .mapToLong(pharmacie -> ChronoUnit.DAYS.between(pharmacie.getDateCreation(), now))
            .max()
            .orElse(0L);

        long approuveesNonActives = pharmacies.stream()
            .filter(pharmacie -> pharmacie.getStatut() == StatutPharmacie.APPROUVEE)
            .count();

        long invitationsExpirees = pharmacies.stream()
            .filter(this::isInvitationExpiree)
            .count();

        return new BiPharmacyFunnelResponse(
            steps,
            new BiPharmacySignalsResponse(
                invitationsExpirees,
                approuveesNonActives,
                attenteEnRetard,
                maxWaitingDays
            )
        );
    }

    private BiPharmacyFunnelStepResponse buildPharmacyStep(
        List<Pharmacie> pharmacies,
        long total,
        StatutPharmacie status,
        String frontendStatus,
        String label
    ) {
        long count = pharmacies.stream()
            .filter(pharmacie -> pharmacie.getStatut() == status)
            .count();

        return new BiPharmacyFunnelStepResponse(
            frontendStatus,
            label,
            count,
            percent(count, total)
        );
    }

    private boolean isInvitationExpiree(Pharmacie pharmacie) {
        if (pharmacie.getStatut() != StatutPharmacie.APPROUVEE) {
            return false;
        }

        if (pharmacie.getDateEnvoiLienActivation() == null) {
            return false;
        }

        return LocalDateTime.now().isAfter(pharmacie.getDateEnvoiLienActivation().plusHours(24));
    }

    private long countReservationsByStatus(List<Reservation> reservations, StatutReservation status) {
        return reservations.stream()
            .filter(reservation -> reservation.getStatus() == status)
            .count();
    }

    private BiUserActivityRowResponse buildUserActivityRow(List<Utilisateur> users, Role role) {
        long total = users.stream()
            .filter(user -> user.getRole() == role)
            .count();

        long active = users.stream()
            .filter(user -> user.getRole() == role)
            .filter(this::isActiveUser)
            .count();

        long inactive = Math.max(total - active, 0);

        return new BiUserActivityRowResponse(
            toFrontendRole(role),
            toLabel(role),
            total,
            active,
            inactive,
            percent(active, total)
        );
    }

    private boolean isActiveUser(Utilisateur utilisateur) {
        return accountDisplayStatusResolver.resolveUserStatus(utilisateur) == AccountDisplayStatus.ACTIF;
    }

    private int percent(long numerator, long denominator) {
        if (denominator == 0) {
            return 0;
        }
        return (int) Math.round((numerator * 100.0) / denominator);
    }

    private String toFrontendRole(Role role) {
        return switch (role) {
            case ADMIN -> "admin";
            case PATIENT -> "patient";
            case PHARMACIEN -> "pharmacien";
            case ASSISTANT -> "assistant";
        };
    }

    private String toLabel(Role role) {
        return switch (role) {
            case ADMIN -> "Administrateurs";
            case PATIENT -> "Patients";
            case PHARMACIEN -> "Pharmaciens";
            case ASSISTANT -> "Assistants";
        };
    }

    private String normalizeCity(String city) {
        if (city == null || city.isBlank()) {
            return "Ville inconnue";
        }
        return city.trim();
    }

    private String toReclamationStatusKey(StatutReclamation status) {
        return switch (status) {
            case OPEN -> "nouvelle";
            case IN_PROGRESS -> "en_cours";
            case RESOLVED -> "traitee";
        };
    }

    private String toReclamationStatusLabel(StatutReclamation status) {
        return switch (status) {
            case OPEN -> "Nouvelles";
            case IN_PROGRESS -> "En cours";
            case RESOLVED -> "Traitees";
        };
    }

    private String toReclamationSourceRoleKey(RoleSourceReclamation role) {
        return switch (role) {
            case PATIENT -> "patient";
            case PHARMACIEN -> "pharmacien";
            case ASSISTANT -> "assistant";
        };
    }

    private String toClaimTypeLabel(Reclamation reclamation) {
        if (reclamation.getClaimType() == TypeReclamation.AUTRE
                && reclamation.getCustomClaimType() != null
                && !reclamation.getCustomClaimType().isBlank()) {
            return reclamation.getCustomClaimType().trim();
        }

        return switch (reclamation.getClaimType()) {
            case RESERVATION_SUIVI -> "Reservation non mise a jour";
            case MEDICAMENT_INDISPONIBLE -> "Medicament non trouve ou manquant";
            case ORDONNANCE_VERIFICATION -> "Probleme de verification d ordonnance";
            case RETARD_RETRAIT -> "Retard de traitement ou de retrait";
            case FACTURATION -> "Erreur de facturation ou de prix";
            case COMPTE_PATIENT -> "Blocage de compte ou de profil patient";
            case STOCK_SYNC -> "Incoherence de stock synchronise";
            case RESERVATION_QUEUE -> "Probleme de flux des reservations";
            case ASSISTANT_ACCESS -> "Acces assistant bloque ou limite";
            case NOTIFICATION_BUG -> "Notifications incorrectes ou dupliquees";
            case CATALOGUE_UPDATE -> "Mise a jour du catalogue impossible";
            case COMPTE_PHARMACIE -> "Parametres du compte pharmacie indisponibles";
            case AUTRE -> "Autre";
        };
    }

    private static final class CityAccumulator {
        private long pharmacyTotal;
        private long pharmacyActive;
        private long reservationCount;
        private long retrievedCount;
    }
    @Override
public BiHeaderKpisResponse getHeaderKpis() {
    List<Pharmacie> pharmacies = pharmacieRepository.findAll();
    List<Reservation> reservations = reservationRepository.findAllWithDetails();

    long networkSize = pharmacies.stream()
        .filter(pharmacie -> pharmacie.getStatut() == StatutPharmacie.ACTIVE)
        .count();

    long networkTotal = pharmacies.size();
    long totalReservations = reservations.size();

    long confirmedOrRetrieved = reservations.stream()
        .filter(reservation ->
            reservation.getStatus() == StatutReservation.CONFIRMED
                || reservation.getStatus() == StatutReservation.RETRIEVED
        )
        .count();

    long expired = reservations.stream()
        .filter(reservation -> reservation.getStatus() == StatutReservation.EXPIRED)
        .count();

    return new BiHeaderKpisResponse(
        networkSize,
        networkTotal,
        percent(networkSize, networkTotal),
        totalReservations,
        percent(confirmedOrRetrieved, totalReservations),
        percent(expired, totalReservations),
        avgConfirmationMinutes(reservations)
    );
}
private int avgConfirmationMinutes(List<Reservation> reservations) {
    List<Long> confirmationMinutes = reservations.stream()
        .filter(reservation -> reservation.getConfirmedAt() != null)
        .map(reservation -> Duration.between(reservation.getCreatedAt(), reservation.getConfirmedAt()).toMinutes())
        .toList();

    if (confirmationMinutes.isEmpty()) {
        return 0;
    }

    return (int) Math.round(
        confirmationMinutes.stream().mapToLong(Long::longValue).average().orElse(0)
    );
}

}
