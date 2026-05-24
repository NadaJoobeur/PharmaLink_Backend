package pharmalink.app.features.pharmacy.assistants.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.repository.AssistantRepository;
import pharmalink.app.domain.comptes.repository.AssistantInvitationRevocationRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacy.assistants.dto.AssistantSetPasswordRequest;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.shared.jwt.JwtUtil;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Set;

// Gere l activation finale d un assistant apres ouverture du lien recu par email.
@Service
@RequiredArgsConstructor
@Transactional
// Implemente l activation finale d un assistant invite.
public class AssistantActivationServiceImpl implements AssistantActivationService {

    private final JwtUtil jwtUtil;
    private final PharmacieRepository pharmacieRepository;
    private final AssistantRepository assistantRepository;
    private final AssistantInvitationRevocationRepository assistantInvitationRevocationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    // Verifie le token assistant puis finalise l activation du compte.
    @Override
    public PharmacienActivationResponse activateAssistant(AssistantSetPasswordRequest request) {
        String token = request.getToken();

        if (!jwtUtil.isAssistantActivationToken(token)) {
            throw new RuntimeException("Token d activation assistant invalide");
        }

        String email = jwtUtil.extractEmail(token);

        if (!jwtUtil.isTokenValid(token, email)) {
            throw new RuntimeException("Token d activation assistant expire ou invalide");
        }

        Long pharmacieId = jwtUtil.extractPharmacieId(token);
        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l id : " + pharmacieId)
                );

        ensureInvitationNotRevoked(email, pharmacieId, token);

        Assistant assistant = assistantRepository.findByEmail(email)
                .map(existingAssistant -> reuseInvitedAssistant(existingAssistant, pharmacieId, email))
                .orElseGet(() -> createAssistantFromToken(email, pharmacie, token));

        // Si l assistant existe deja en base, les donnees actuelles restent la source de verite.
        assistant.markActive(passwordEncoder.encode(request.getPassword()), LocalDateTime.now());
        assistantRepository.save(assistant);

        return PharmacienActivationResponse.builder()
                .message("Compte assistant active avec succes")
                .email(email)
                .build();
    }

    // Reutilise l assistant deja enregistre quand il doit simplement terminer son activation.
    private Assistant reuseInvitedAssistant(Assistant assistant, Long pharmacieId, String email) {
        if (!assistant.getPharmacie().getId().equals(pharmacieId)) {
            throw new RuntimeException("L invitation assistant ne correspond pas a cette pharmacie");
        }

        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.ACTIVE) {
            throw new RuntimeException("Un compte assistant actif existe deja avec cet email : " + email);
        }

        return assistant;
    }

    // Conserve la compatibilite avec les liens qui doivent encore recreer l assistant depuis le token.
    private Assistant createAssistantFromToken(String email, Pharmacie pharmacie, String token) {
        String nom = jwtUtil.extractAssistantNom(token);
        String prenom = jwtUtil.extractAssistantPrenom(token);
        String telephone = jwtUtil.extractAssistantTelephone(token);
        Set<PermissionAssistant> permissions = jwtUtil.extractAssistantPermissions(token);

        if (utilisateurRepository.existsByEmail(email)) {
            throw new RuntimeException("Un compte existe deja avec cet email");
        }

        return new Assistant(email, nom, prenom, telephone, pharmacie, permissions);
    }

    // Bloque les anciens liens d activation explicitement revoques par la pharmacie.
    private void ensureInvitationNotRevoked(String email, Long pharmacieId, String token) {
        assistantInvitationRevocationRepository.findByEmailAndPharmacieId(email, pharmacieId)
                .ifPresent(revocation -> {
                    LocalDateTime tokenIssuedAt = LocalDateTime.ofInstant(
                            jwtUtil.extractIssuedAt(token).toInstant(),
                            ZoneId.systemDefault()
                    );

                    if (!tokenIssuedAt.isAfter(revocation.getRevokedAt())) {
                        throw new BadRequestException("Cette invitation assistant n est plus valide.");
                    }
                });
    }
}
