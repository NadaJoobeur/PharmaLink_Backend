package pharmalink.app.features.pharmacy.assistants.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.AssistantInvitationRevocation;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.repository.AssistantRepository;
import pharmalink.app.domain.comptes.repository.AssistantInvitationRevocationRepository;
import pharmalink.app.domain.comptes.repository.PharmacienRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.notifications.repository.NotificationUtilisateurRepository;
import pharmalink.app.domain.notifications.repository.PushSubscriptionRepository;
import pharmalink.app.domain.reclamations.repository.ReclamationRepository;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantCreateRequest;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantResponse;
import pharmalink.app.features.pharmacy.assistants.dto.UpdateAssistantRequest;
import pharmalink.app.features.pharmacy.assistants.dto.UpdateAssistantStatusRequest;
import pharmalink.app.features.pharmacy.assistants.mapper.AssistantMapper;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.shared.jwt.JwtUtil;
import pharmalink.app.shared.mail.EmailService;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

// Gere la creation, le renvoi d'invitation et la lecture des assistants d'une pharmacie.
@Service
@RequiredArgsConstructor
@Transactional
// Implemente la gestion quotidienne des assistants d'une pharmacie.
public class AssistantServiceImpl implements AssistantService {

    private final PharmacienRepository pharmacienRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final AssistantRepository assistantRepository;
    private final AssistantInvitationRevocationRepository assistantInvitationRevocationRepository;
    private final NotificationUtilisateurRepository notificationUtilisateurRepository;
    private final PushSubscriptionRepository pushSubscriptionRepository;
    private final ReclamationRepository reclamationRepository;
    private final AssistantMapper assistantMapper;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.frontend.assistant-activation-url}")
    private String assistantActivationUrl;

    @Override
    // Cree ou reinvite un assistant puis envoie le lien d'activation.
    public PharmacienActivationResponse createAssistant(AssistantCreateRequest request, String pharmacienEmail) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new RuntimeException("Pharmacien connecte introuvable"));

        Assistant assistant = assistantRepository.findByEmail(request.getEmail())
                .map(existingAssistant -> reusePendingAssistant(existingAssistant, request, pharmacien))
                .orElseGet(() -> createPendingAssistant(request, pharmacien));

        clearInvitationRevocation(assistant.getEmail(), assistant.getPharmacie().getId());

        String activationToken = jwtUtil.generateAssistantActivationToken(
                assistant.getEmail(),
                assistant.getPharmacie().getId(),
                assistant.getNom(),
                assistant.getPrenom(),
                assistant.getTelephone(),
                assistant.getPermissions()
        );

        String activationLink = assistantActivationUrl + "?token=" +
                URLEncoder.encode(activationToken, StandardCharsets.UTF_8);

        emailService.sendAssistantActivationEmail(
                assistant.getEmail(),
                assistant.getPrenom() + " " + assistant.getNom(),
                pharmacien.getPharmacie().getNom(),
                activationLink
        );

        return PharmacienActivationResponse.builder()
                .message("Lien d'activation assistant envoye avec succes")
                .email(assistant.getEmail())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne les assistants rattaches a la pharmacie du pharmacien connecte.
    public List<AssistantResponse> getAssistantsByPharmacien(String pharmacienEmail) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new RuntimeException("Pharmacien connecte introuvable"));

        return assistantRepository.findAllByPharmacieIdOrderByDateInscriptionDesc(
                        pharmacien.getPharmacie().getId()
                )
                .stream()
                .map(assistantMapper::toResponse)
                .toList();
    }

    @Override
    // Met a jour les informations metier d un assistant, meme s il est encore en attente d activation.
    public AssistantResponse updateAssistant(
            Long assistantId,
            UpdateAssistantRequest request,
            String pharmacienEmail
    ) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Pharmacien connecte introuvable"));

        Assistant assistant = assistantRepository
                .findByIdAndPharmacieId(assistantId, pharmacien.getPharmacie().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Assistant introuvable pour cette pharmacie"));

        assistant.refreshInvitationData(
                request.getNom().trim(),
                request.getPrenom().trim(),
                request.getTelephone().trim(),
                request.getPermissions()
        );

        if (request.getStatut() != null) {
            validateEditableStatus(request.getStatut());
            validateAssistantStatusUpdateEligibility(assistant);

            assistant.setStatut(request.getStatut());
            assistant.setSuspendedByPharmacy(Boolean.FALSE);
            assistant.setStatutAvantSuspensionPharmacie(null);
        }

        Assistant savedAssistant = assistantRepository.save(assistant);
        return assistantMapper.toResponse(savedAssistant);
    }

    @Override
    // Supprime l assistant, purge les donnees techniques et detache l historique metier utile.
    public MessageResponse deleteAssistant(Long assistantId, String pharmacienEmail) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Pharmacien connecte introuvable"));

        Assistant assistant = assistantRepository
                .findByIdAndPharmacieId(assistantId, pharmacien.getPharmacie().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Assistant introuvable pour cette pharmacie"));

        revokeInvitation(assistant);
        detachOrDeleteLinkedData(assistant);

        try {
            assistantRepository.delete(assistant);
            assistantRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException(
                    "Suppression impossible car cet assistant est encore lie a des donnees."
            );
        }

        return new MessageResponse("Assistant supprime avec succes.");
    }

    @Override
    // Met a jour le statut d'un assistant deja active pour la pharmacie du pharmacien connecte.
    public AssistantResponse updateAssistantStatus(
            Long assistantId,
            UpdateAssistantStatusRequest request,
            String pharmacienEmail
    ) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Pharmacien connecte introuvable"));

        Assistant assistant = assistantRepository
                .findByIdAndPharmacieId(assistantId, pharmacien.getPharmacie().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Assistant introuvable pour cette pharmacie"));

        validateEditableStatus(request.getStatut());
        validateAssistantStatusUpdateEligibility(assistant);

        assistant.setStatut(request.getStatut());
        assistant.setSuspendedByPharmacy(Boolean.FALSE);
        assistant.setStatutAvantSuspensionPharmacie(null);

        Assistant savedAssistant = assistantRepository.save(assistant);
        return assistantMapper.toResponse(savedAssistant);
    }

    // Reutilise un assistant en attente pour renvoyer un nouveau mail avec les dernieres donnees saisies.
    private Assistant reusePendingAssistant(
            Assistant assistant,
            AssistantCreateRequest request,
            Pharmacien pharmacien
    ) {
        if (!assistant.getPharmacie().getId().equals(pharmacien.getPharmacie().getId())) {
            throw new RuntimeException("Email deja utilise : " + request.getEmail());
        }

        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.ACTIVE) {
            throw new RuntimeException("Cet assistant est deja actif");
        }

        assistant.refreshInvitationData(
                request.getNom(),
                request.getPrenom(),
                request.getTelephone(),
                request.getPermissions()
        );
        assistant.markPendingActivation(generateTemporaryPassword(), LocalDateTime.now());
        return assistantRepository.save(assistant);
    }

    // Cree une nouvelle ligne assistant des l'envoi du premier mail d'invitation.
    private Assistant createPendingAssistant(AssistantCreateRequest request, Pharmacien pharmacien) {
        if (utilisateurRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email deja utilise : " + request.getEmail());
        }

        Assistant assistant = new Assistant(
                request.getEmail(),
                request.getNom(),
                request.getPrenom(),
                request.getTelephone(),
                pharmacien.getPharmacie(),
                request.getPermissions()
        );

        assistant.markPendingActivation(generateTemporaryPassword(), LocalDateTime.now());
        return assistantRepository.save(assistant);
    }

    // Autorise seulement la bascule entre les deux statuts metier visibles.
    private void validateEditableStatus(StatutUtilisateur statut) {
        if (statut != StatutUtilisateur.ACTIF && statut != StatutUtilisateur.SUSPENDED) {
            throw new BadRequestException(
                    "Le pharmacien peut seulement changer le statut d un assistant entre ACTIF et SUSPENDED."
            );
        }
    }

    // Interdit la modification de statut tant que l assistant n a pas active son compte.
    private void validateAssistantStatusUpdateEligibility(Assistant assistant) {
        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.EN_ATTENTE_ACTIVATION) {
            throw new BadRequestException(
                    "Un assistant en attente d activation ne peut pas encore etre suspendu ou reactive."
            );
        }
    }

    // Genere un mot de passe temporaire inutilisable tant que l'assistant n'a pas active son compte.
    private String generateTemporaryPassword() {
        return passwordEncoder.encode(UUID.randomUUID().toString());
    }

    // Supprime les donnees techniques et detache les reclamations tout en conservant leur historique.
    private void detachOrDeleteLinkedData(Assistant assistant) {
        Long assistantUserId = assistant.getId();

        if (assistantUserId == null) {
            return;
        }

        pushSubscriptionRepository.deleteByUtilisateurId(assistantUserId);
        notificationUtilisateurRepository.deleteByUtilisateurId(assistantUserId);
        reclamationRepository.clearSenderUserBySenderUserId(assistantUserId);
    }

    // Memorise la revocation de l invitation pour invalider tout ancien lien d activation.
    private void revokeInvitation(Assistant assistant) {
        assistantInvitationRevocationRepository
                .findByEmailAndPharmacieId(assistant.getEmail(), assistant.getPharmacie().getId())
                .ifPresentOrElse(
                        existingRevocation -> existingRevocation.setRevokedAt(LocalDateTime.now()),
                        () -> assistantInvitationRevocationRepository.save(
                                new AssistantInvitationRevocation(
                                        assistant.getEmail(),
                                        assistant.getPharmacie().getId(),
                                        LocalDateTime.now()
                                )
                        )
                );
    }

    // Le renvoi d invitation doit lever toute ancienne revocation sur le meme couple email/pharmacie.
    private void clearInvitationRevocation(String email, Long pharmacieId) {
        assistantInvitationRevocationRepository.deleteByEmailAndPharmacieId(email, pharmacieId);
    }
}
