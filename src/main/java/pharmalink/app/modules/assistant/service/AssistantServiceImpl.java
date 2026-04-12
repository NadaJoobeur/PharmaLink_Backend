package pharmalink.app.modules.assistant.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.modules.assistant.dto.AssistantCreateRequest;
import pharmalink.app.modules.assistant.dto.AssistantResponse;
import pharmalink.app.modules.assistant.mapper.AssistantMapper;
import pharmalink.app.modules.assistant.model.Assistant;
import pharmalink.app.modules.assistant.model.StatutAssistant;
import pharmalink.app.modules.assistant.repo.AssistantRepository;
import pharmalink.app.modules.auth.dto.ActivationResponse;
import pharmalink.app.modules.auth.repo.UtilisateurRepository;
import pharmalink.app.modules.pharmacien.model.Pharmacien;
import pharmalink.app.modules.pharmacien.repo.PharmacienRepository;
import pharmalink.app.shared.service.EmailService;
import pharmalink.app.shared.util.JwtUtil;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

// Gère la création, le renvoi d'invitation et la lecture des assistants d'une pharmacie.
@Service
@RequiredArgsConstructor
@Transactional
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

    // Crée un assistant en attente ou renvoie le mail si son activation n'est pas encore finalisée.
    @Override
    public ActivationResponse createAssistant(AssistantCreateRequest request, String pharmacienEmail) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new RuntimeException("Pharmacien connecté introuvable"));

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

        return ActivationResponse.builder()
                .message("Lien d'activation assistant envoyé avec succès")
                .email(assistant.getEmail())
                .build();
    }

    // Retourne tous les assistants de la pharmacie, y compris ceux encore en attente d'activation.
    @Override
    @Transactional(readOnly = true)
    public List<AssistantResponse> getAssistantsByPharmacien(String pharmacienEmail) {
        Pharmacien pharmacien = pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new RuntimeException("Pharmacien connecté introuvable"));

        return assistantRepository.findAllByPharmacieIdOrderByDateInscriptionDesc(
                        pharmacien.getPharmacie().getId()
                )
                .stream()
                .map(assistantMapper::toResponse)
                .toList();
    }

    // Réutilise un assistant en attente pour renvoyer un nouveau mail avec les dernières données saisies.
    private Assistant reusePendingAssistant(Assistant assistant,
                                            AssistantCreateRequest request,
                                            Pharmacien pharmacien) {
        if (!assistant.getPharmacie().getId().equals(pharmacien.getPharmacie().getId())) {
            throw new RuntimeException("Email déjà utilisé : " + request.getEmail());
        }

        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.ACTIVE) {
            throw new RuntimeException("Cet assistant est déjà actif");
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

    // Crée une nouvelle ligne assistant dès l'envoi du premier mail d'invitation.
    private Assistant createPendingAssistant(AssistantCreateRequest request, Pharmacien pharmacien) {
        if (utilisateurRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email déjà utilisé : " + request.getEmail());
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

    // Génère un mot de passe temporaire inutilisable tant que l'assistant n'a pas activé son compte.
    private String generateTemporaryPassword() {
        return passwordEncoder.encode(UUID.randomUUID().toString());
    }
}
