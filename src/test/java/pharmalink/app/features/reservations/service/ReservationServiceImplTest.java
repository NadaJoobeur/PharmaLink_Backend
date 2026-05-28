package pharmalink.app.features.reservations.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.StatutReservation;
import pharmalink.app.domain.reservations.repository.ReservationRepository;
import pharmalink.app.features.notifications.service.NotificationPharmacieService;
import pharmalink.app.features.notifications.service.PatientNotificationWriter;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.mapper.ReservationMapper;
import pharmalink.app.security.CurrentUserService;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;

@ExtendWith(MockitoExtension.class)
// Verifies role-based status changes for reservation updates.
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private PharmacieRepository pharmacieRepository;

    @Mock
    private MedicamentRepository medicationRepository;

    @Mock
    private ReservationMapper reservationMapper;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private NotificationPatientRepository notificationRepository;

    @Mock
    private NotificationPharmacieService notificationPharmacieService;

    @Mock
    private PatientNotificationWriter patientNotificationWriter;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    // Rejects a patient trying to confirm a reservation directly.
    @Test
    void updateStatutReservationRejectsPatientConfirmation() {
        Patient patient = buildPatient(10L);
        Reservation reservation = buildReservation(5L, patient, StatutReservation.PENDING);
        MettreAJourStatutReservationRequest request = new MettreAJourStatutReservationRequest();
        request.setStatus("confirmed");

        when(currentUserService.getAuthenticatedUser()).thenReturn(patient);
        when(reservationRepository.findByIdAndPatientIdWithDetailsForUpdate(5L, 10L))
                .thenReturn(java.util.Optional.of(reservation));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> reservationService.updateStatutReservation("5", request)
        );

        assertThat(exception.getMessage())
                .isEqualTo("Impossible de passer au statut 'confirmed' depuis 'pending'.");
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    // Allows a patient to cancel an eligible reservation.
    @Test
    void updateStatutReservationAllowsPatientCancellation() {
        Patient patient = buildPatient(10L);
        Reservation reservation = buildReservation(5L, patient, StatutReservation.PENDING);
        MettreAJourStatutReservationRequest request = new MettreAJourStatutReservationRequest();
        request.setStatus("cancelled");
        ReservationResponse mappedResponse = ReservationResponse.builder()
                .reservationId(5L)
                .status("cancelled")
                .medications(List.of())
                .statusHistory(List.of())
                .build();

        when(currentUserService.getAuthenticatedUser()).thenReturn(patient);
        when(reservationRepository.findByIdAndPatientIdWithDetailsForUpdate(5L, 10L))
                .thenReturn(java.util.Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);
        when(reservationMapper.toResponse(reservation)).thenReturn(mappedResponse);

        ReservationResponse response = reservationService.updateStatutReservation("5", request);

        assertThat(response.getStatus()).isEqualTo("cancelled");
        assertThat(reservation.getStatus()).isEqualTo(StatutReservation.CANCELLED);
        verify(reservationRepository).save(reservation);
        verify(notificationPharmacieService).creerNotification(
                eq(reservation.getPharmacie()),
                eq(TypeNotificationPharmacie.RESERVATION_ANNULEE),
                eq("Réservation annulée"),
                eq("La réservation #5 a été annulée par le patient. Le stock réservé est de nouveau disponible."),
                eq(null),
                eq(5L)
        );
    }

    // Envoie au patient une confirmation qui mentionne l'heure limite de retrait.
    @Test
    void updateStatutReservationIncludesExpirationTimeInPatientConfirmationMessage() {
        Pharmacie pharmacie = new Pharmacie();
        pharmacie.setId(2L);
        pharmacie.setNom("Pharmacie Test");

        Patient patient = buildPatient(10L);
        Reservation reservation = new Reservation();
        reservation.setId(5L);
        reservation.setPatient(patient);
        reservation.setPharmacie(pharmacie);
        reservation.setHasOrdonnance(false);
        reservation.setStatus(StatutReservation.PENDING);

        MettreAJourStatutReservationRequest request = new MettreAJourStatutReservationRequest();
        request.setStatus("confirmed");

        ReservationResponse mappedResponse = ReservationResponse.builder()
                .reservationId(5L)
                .status("confirmed")
                .medications(List.of())
                .statusHistory(List.of())
                .build();

        UtilisateurPharmacienDouble pharmacien = new UtilisateurPharmacienDouble();
        pharmacien.setId(22L);
        pharmacien.setRole(Role.PHARMACIEN);
        pharmacien.setPharmacie(pharmacie);

        when(currentUserService.getAuthenticatedUser()).thenReturn(pharmacien);
        when(reservationRepository.findByIdAndPharmacieIdWithDetailsForUpdate(5L, 2L))
                .thenReturn(java.util.Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);
        when(reservationMapper.toResponse(reservation)).thenReturn(mappedResponse);

        reservationService.updateStatutReservation("5", request);

        ArgumentCaptor<String> titleCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);

        verify(patientNotificationWriter).createReservationNotification(
                eq(patient),
                eq(5L),
                titleCaptor.capture(),
                messageCaptor.capture()
        );

        assertThat(titleCaptor.getValue()).isEqualTo("Réservation confirmée");
        assertThat(messageCaptor.getValue())
                .startsWith("Votre réservation #5 auprès de Pharmacie Test a été confirmée.")
                .contains("Merci de récupérer vos médicaments avant le ")
                .contains("à");
    }

    // Rejects an assistant without reservation permission on shared reservation access.
    @Test
    void getReservationsRejectsAssistantWithoutReservationsPermission() {
        Assistant assistant = buildAssistantWithoutPermission(20L);

        when(currentUserService.getAuthenticatedUser()).thenReturn(assistant);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> reservationService.getReservations()
        );

        assertThat(exception.getMessage()).isEqualTo(
                "La permission assistant est requise pour la gestion des reservations."
        );
        verify(reservationRepository, never()).findAllByPharmacieIdWithDetails(any());
    }

    // Builds a patient aggregate for reservation authorization tests.
    private Patient buildPatient(Long patientId) {
        Patient patient = new Patient();
        patient.setId(patientId);
        patient.setEmail("patient@test.local");
        patient.setRole(pharmalink.app.domain.comptes.model.Role.PATIENT);
        return patient;
    }

    // Builds an assistant aggregate without reservation permission.
    private Assistant buildAssistantWithoutPermission(Long assistantId) {
        Pharmacie pharmacie = new Pharmacie();
        pharmacie.setId(3L);
        pharmacie.setNom("Pharmacie Assistant");

        Assistant assistant = new Assistant();
        assistant.setId(assistantId);
        assistant.setEmail("assistant@test.local");
        assistant.setRole(pharmalink.app.domain.comptes.model.Role.ASSISTANT);
        assistant.setPharmacie(pharmacie);
        assistant.setPermissions(java.util.EnumSet.of(PermissionAssistant.STOCK));
        return assistant;
    }

    // Builds a reservation aggregate scoped to one patient and pharmacy.
    private Reservation buildReservation(Long reservationId, Patient patient, StatutReservation status) {
        Pharmacie pharmacie = new Pharmacie();
        pharmacie.setId(2L);
        pharmacie.setNom("Pharmacie Test");

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatient(patient);
        reservation.setPharmacie(pharmacie);
        reservation.setHasOrdonnance(false);
        reservation.setStatus(status);
        return reservation;
    }

    // Double minimal pour injecter un pharmacien lié à une pharmacie.
    private static final class UtilisateurPharmacienDouble extends pharmalink.app.domain.comptes.model.EmployePharmacie {
    }
}
