package pharmalink.app.features.pharmacy.assistants.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pharmalink.app.domain.accounts.model.Assistant;
import pharmalink.app.domain.accounts.model.Pharmacien;
import pharmalink.app.domain.accounts.model.StatutAssistant;
import pharmalink.app.domain.accounts.repository.PharmacienRepository;
import pharmalink.app.domain.accounts.repository.UtilisateurRepository;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantCreateRequest;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantResponse;
import pharmalink.app.features.pharmacy.assistants.mapper.AssistantMapper;
import pharmalink.app.domain.accounts.repository.AssistantRepository;
import pharmalink.app.shared.jwt.JwtUtil;
import pharmalink.app.shared.mail.EmailService;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

// GÃ¨re la crÃ©ation, le renvoi d'invitation et la lecture des assistants d'une pharmacie.
@Service
@RequiredArgsConstructor
@Transactional
// Implemente la gestion quotidienne des assistants d'une pharmacie.
public class AssistantServiceImpl implements AssistantService {

    private final PharmacienRepository pharmacienRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final AssistantRepository assistantRepository;
    private final AssistantMapper assistantMapper;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.frontend.assistant-activation-url}")
    private String assistantActivationUrl;

    // CrÃ©e un assistant en attente ou renvoie le mail si son activation n'est pas encore finalisÃ©e.
    @Override
// Cree ou reinvite un assistant puis envoie le lien d'activation.
    public PharmacienActivationResponse createAssistant(AssistantCreateRequest request, String pharmacienEmail) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new RuntimeException("Pharmacien connectÃ© introuvable"));

        Assistant assistant = assistantRepository.findByEmail(request.getEmail())
                .map(existingAssistant -> reusePendingAssistant(existingAssistant, request, pharmacien))
                .orElseGet(() -> createPendingAssistant(request, pharmacien));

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
                .message("Lien d'activation assistant envoyÃ© avec succÃ¨s")
                .email(assistant.getEmail())
                .build();
    }

    // Retourne tous les assistants de la pharmacie, y compris ceux encore en attente d'activation.
    @Override
    @Transactional(readOnly = true)
// Retourne les assistants rattaches a la pharmacie du pharmacien connecte.
    public List<AssistantResponse> getAssistantsByPharmacien(String pharmacienEmail) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new RuntimeException("Pharmacien connectÃ© introuvable"));

        return assistantRepository.findAllByPharmacieIdOrderByDateInscriptionDesc(
                        pharmacien.getPharmacie().getId()
                )
                .stream()
                .map(assistantMapper::toResponse)
                .toList();
    }

    // RÃ©utilise un assistant en attente pour renvoyer un nouveau mail avec les derniÃ¨res donnÃ©es saisies.
    private Assistant reusePendingAssistant(Assistant assistant,
                                            AssistantCreateRequest request,
                                            Pharmacien pharmacien) {
        if (!assistant.getPharmacie().getId().equals(pharmacien.getPharmacie().getId())) {
            throw new RuntimeException("Email dÃ©jÃ  utilisÃ© : " + request.getEmail());
        }

        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.ACTIVE) {
            throw new RuntimeException("Cet assistant est dÃ©jÃ  actif");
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

    // CrÃ©e une nouvelle ligne assistant dÃ¨s l'envoi du premier mail d'invitation.
    private Assistant createPendingAssistant(AssistantCreateRequest request, Pharmacien pharmacien) {
        if (utilisateurRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email dÃ©jÃ  utilisÃ© : " + request.getEmail());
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

    // GÃ©nÃ¨re un mot de passe temporaire inutilisable tant que l'assistant n'a pas activÃ© son compte.
    private String generateTemporaryPassword() {
        return passwordEncoder.encode(UUID.randomUUID().toString());
    }
}

