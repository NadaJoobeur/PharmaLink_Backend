package pharmalink.app.features.reclamations.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.reclamations.repository.ReclamationRepository;
import pharmalink.app.features.reclamations.dto.CreerReclamationRequest;
import pharmalink.app.features.reclamations.mapper.ReclamationMapper;
import pharmalink.app.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
// Verifies assistant permission checks for reclamation workflows.
class ReclamationServiceImplTest {

    @Mock
    private ReclamationRepository reclamationRepository;

    @Mock
    private ReclamationMapper reclamationMapper;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private ReclamationServiceImpl reclamationService;

    // Rejects reclamation listing when the assistant lacks reclamation permission.
    @Test
    void getCurrentUserReclamationsRejectsAssistantWithoutPermission() {
        Assistant assistant = buildAssistantWithoutReclamationPermission();

        when(currentUserService.getAuthenticatedUser()).thenReturn(assistant);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> reclamationService.getCurrentUserReclamations()
        );

        assertThat(exception.getMessage()).isEqualTo("Assistant permission is required for reclamation management.");
        verify(reclamationRepository, never()).findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(assistant.getEmail());
    }

    // Rejects reclamation creation when the assistant lacks reclamation permission.
    @Test
    void createRejectsAssistantWithoutPermission() {
        Assistant assistant = buildAssistantWithoutReclamationPermission();
        CreerReclamationRequest request = new CreerReclamationRequest();
        request.setSourceRole("assistant");
        request.setSenderName("Assistant Test");
        request.setSenderEmail("assistant@test.local");
        request.setClaimType("assistant_access");
        request.setMessage("This assistant complaint should be blocked without permission.");

        when(currentUserService.getAuthenticatedUser()).thenReturn(assistant);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> reclamationService.create(request)
        );

        assertThat(exception.getMessage()).isEqualTo("Assistant permission is required for reclamation management.");
        verify(reclamationRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    // Rejects a patient trying to send a reclamation with a forged source role.
    @Test
    void createRejectsForgedSourceRole() {
        Patient patient = new Patient();
        patient.setId(60L);
        patient.setEmail("patient@test.local");
        patient.setRole(Role.PATIENT);

        CreerReclamationRequest request = new CreerReclamationRequest();
        request.setSourceRole("pharmacien");
        request.setSenderName("Patient Test");
        request.setSenderEmail("patient@test.local");
        request.setClaimType("compte_patient");
        request.setMessage("This forged role request must be rejected by the backend.");

        when(currentUserService.getAuthenticatedUser()).thenReturn(patient);
        when(currentUserService.getAuthenticatedEmail()).thenReturn("patient@test.local");

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> reclamationService.create(request)
        );

        assertThat(exception.getMessage()).isEqualTo("sourceRole must match authenticated user role");
        verify(reclamationRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    // Builds an assistant aggregate without reclamation permission.
    private Assistant buildAssistantWithoutReclamationPermission() {
        Assistant assistant = new Assistant();
        assistant.setId(50L);
        assistant.setEmail("assistant@test.local");
        assistant.setRole(Role.ASSISTANT);
        assistant.setPermissions(EnumSet.of(PermissionAssistant.STOCK));
        return assistant;
    }
}
