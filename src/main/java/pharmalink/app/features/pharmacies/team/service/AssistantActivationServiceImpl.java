package pharmalink.app.features.pharmacies.team.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.features.pharmacies.model.Pharmacie;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacies.team.dto.AssistantSetPasswordRequest;
import pharmalink.app.features.pharmacies.team.repository.AssistantRepository;
import pharmalink.app.features.users.model.Assistant;
import pharmalink.app.features.users.model.PermissionAssistant;
import pharmalink.app.features.users.model.StatutAssistant;
import pharmalink.app.features.users.repository.UtilisateurRepository;
import pharmalink.app.shared.jwt.JwtUtil;

import java.time.LocalDateTime;
import java.util.Set;

// GÃ¨re l'activation finale d'un assistant aprÃ¨s ouverture du lien reÃ§u par email.
@Service
@RequiredArgsConstructor
@Transactional
// Implemente l'activation finale d'un assistant invite.
public class AssistantActivationServiceImpl implements AssistantActivationService {

    private final JwtUtil jwtUtil;
    private final PharmacieRepository pharmacieRepository;
    private final AssistantRepository assistantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    // Active un assistant existant ou finalise un ancien token gÃ©nÃ©rÃ© avant cette Ã©volution.
    @Override
// Verifie le token assistant puis finalise l'activation du compte.
    public PharmacienActivationResponse activateAssistant(AssistantSetPasswordRequest request) {
        String token = request.getToken();

        if (!jwtUtil.isAssistantActivationToken(token)) {
            throw new RuntimeException("Token d'activation assistant invalide");
        }

        String email = jwtUtil.extractEmail(token);

        if (!jwtUtil.isTokenValid(token, email)) {
            throw new RuntimeException("Token d'activation assistant expirÃ© ou invalide");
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

        return PharmacienActivationResponse.builder()
                .message("Compte assistant activÃ© avec succÃ¨s")
                .email(email)
                .build();
    }

    // RÃ©utilise l'assistant dÃ©jÃ  enregistrÃ© quand il a simplement besoin de terminer son activation.
    private Assistant reuseInvitedAssistant(Assistant assistant, Long pharmacieId, String email) {
        if (!assistant.getPharmacie().getId().equals(pharmacieId)) {
            throw new RuntimeException("L'invitation assistant ne correspond pas Ã  cette pharmacie");
        }

        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.ACTIVE) {
            throw new RuntimeException("Un compte assistant actif existe dÃ©jÃ  avec cet email : " + email);
        }

        return assistant;
    }

    // Conserve la compatibilitÃ© avec les anciens liens qui crÃ©aient l'assistant seulement Ã  l'activation.
    private Assistant createAssistantFromLegacyToken(String email,
                                                     Pharmacie pharmacie,
                                                     String nom,
                                                     String prenom,
                                                     String telephone,
                                                     Set<PermissionAssistant> permissions) {
        if (utilisateurRepository.existsByEmail(email)) {
            throw new RuntimeException("Un compte existe dÃ©jÃ  avec cet email");
        }

        return new Assistant(email, nom, prenom, telephone, pharmacie, permissions);
    }
}
