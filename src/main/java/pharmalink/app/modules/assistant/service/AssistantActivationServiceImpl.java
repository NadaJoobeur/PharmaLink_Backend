package pharmalink.app.modules.assistant.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.modules.assistant.dto.AssistantSetPasswordRequest;
import pharmalink.app.modules.assistant.model.Assistant;
import pharmalink.app.modules.assistant.model.PermissionAssistant;
import pharmalink.app.modules.assistant.model.StatutAssistant;
import pharmalink.app.modules.assistant.repo.AssistantRepository;
import pharmalink.app.modules.auth.dto.ActivationResponse;
import pharmalink.app.modules.auth.repo.UtilisateurRepository;
import pharmalink.app.modules.pharmacie.model.Pharmacie;
import pharmalink.app.modules.pharmacie.repo.PharmacieRepository;
import pharmalink.app.shared.exception.ResourceNotFoundException;
import pharmalink.app.shared.util.JwtUtil;

import java.time.LocalDateTime;
import java.util.Set;

// Gère l'activation finale d'un assistant après ouverture du lien reçu par email.
@Service
@RequiredArgsConstructor
@Transactional
public class AssistantActivationServiceImpl implements AssistantActivationService {

    private final JwtUtil jwtUtil;
    private final PharmacieRepository pharmacieRepository;
    private final AssistantRepository assistantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    // Active un assistant existant ou finalise un ancien token généré avant cette évolution.
    @Override
    public ActivationResponse activateAssistant(AssistantSetPasswordRequest request) {
        String token = request.getToken();

        if (!jwtUtil.isAssistantActivationToken(token)) {
            throw new RuntimeException("Token d'activation assistant invalide");
        }

        String email = jwtUtil.extractEmail(token);

        if (!jwtUtil.isTokenValid(token, email)) {
            throw new RuntimeException("Token d'activation assistant expiré ou invalide");
        }

        Long pharmacieId = jwtUtil.extractPharmacieId(token);
        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + pharmacieId)
                );

        String nom = jwtUtil.extractAssistantNom(token);
        String prenom = jwtUtil.extractAssistantPrenom(token);
        String telephone = jwtUtil.extractAssistantTelephone(token);
        Set<PermissionAssistant> permissions = jwtUtil.extractAssistantPermissions(token);

        Assistant assistant = assistantRepository.findByEmail(email)
                .map(existingAssistant -> reuseInvitedAssistant(existingAssistant, pharmacieId, email))
                .orElseGet(() -> createAssistantFromLegacyToken(email, pharmacie, nom, prenom, telephone, permissions));

        assistant.refreshInvitationData(nom, prenom, telephone, permissions);
        assistant.markActive(passwordEncoder.encode(request.getPassword()), LocalDateTime.now());
        assistantRepository.save(assistant);

        return ActivationResponse.builder()
                .message("Compte assistant activé avec succès")
                .email(email)
                .build();
    }

    // Réutilise l'assistant déjà enregistré quand il a simplement besoin de terminer son activation.
    private Assistant reuseInvitedAssistant(Assistant assistant, Long pharmacieId, String email) {
        if (!assistant.getPharmacie().getId().equals(pharmacieId)) {
            throw new RuntimeException("L'invitation assistant ne correspond pas à cette pharmacie");
        }

        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.ACTIVE) {
            throw new RuntimeException("Un compte assistant actif existe déjà avec cet email : " + email);
        }

        return assistant;
    }

    // Conserve la compatibilité avec les anciens liens qui créaient l'assistant seulement à l'activation.
    private Assistant createAssistantFromLegacyToken(String email,
                                                     Pharmacie pharmacie,
                                                     String nom,
                                                     String prenom,
                                                     String telephone,
                                                     Set<PermissionAssistant> permissions) {
        if (utilisateurRepository.existsByEmail(email)) {
            throw new RuntimeException("Un compte existe déjà avec cet email");
        }

        return new Assistant(email, nom, prenom, telephone, pharmacie, permissions);
    }
}
