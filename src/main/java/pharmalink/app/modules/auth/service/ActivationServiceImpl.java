package pharmalink.app.modules.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.modules.auth.dto.ActivationRequest;
import pharmalink.app.modules.auth.dto.ActivationResponse;
import pharmalink.app.modules.pharmacie.model.Pharmacie;
import pharmalink.app.modules.pharmacie.model.StatutPharmacie;
import pharmalink.app.modules.pharmacie.repo.PharmacieRepository;
import pharmalink.app.modules.pharmacien.model.Pharmacien;
import pharmalink.app.modules.pharmacien.repo.PharmacienRepository;
import pharmalink.app.shared.exception.ResourceNotFoundException;
import pharmalink.app.shared.util.JwtUtil;

@Service
@RequiredArgsConstructor
@Transactional
public class ActivationServiceImpl implements ActivationService {

    private final JwtUtil jwtUtil;
    private final PharmacieRepository pharmacieRepository;
    private final PharmacienRepository pharmacienRepository;
    private final PasswordEncoder passwordEncoder;

    // Cette méthode vérifie le token, crée le pharmacien et enregistre le mot de passe hashé.
    @Override
    public ActivationResponse activatePharmacien(ActivationRequest request) {
        String token = request.getToken();

        if (!jwtUtil.isPharmacyActivationToken(token)) {
            throw new RuntimeException("Token d'activation invalide");
        }

        String email = jwtUtil.extractEmail(token);
        Long pharmacieId = jwtUtil.extractPharmacieId(token);
        
        if (!jwtUtil.isTokenValid(token, email)) {
            throw new RuntimeException("Token d'activation expiré ou invalide");
        }

        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + pharmacieId)
                );

        if (pharmacie.getStatut() != StatutPharmacie.VALIDEE) {
            throw new RuntimeException("Cette pharmacie n'est pas encore validée");
        }

        if (!pharmacie.getOwnerEmail().equalsIgnoreCase(email)) {
            throw new RuntimeException("Le token ne correspond pas au propriétaire de cette pharmacie");
        }

        if (pharmacienRepository.existsByEmail(email)) {
            throw new RuntimeException("Le compte pharmacien est déjà activé pour cet email");
        }

        Pharmacien pharmacien = new Pharmacien(
                pharmacie.getOwnerEmail(),
                passwordEncoder.encode(request.getPassword()),
                pharmacie.getOwnerNom(),
                pharmacie.getOwnerPrenom(),
                pharmacie.getOwnerTelephone(),
                pharmacie
        );

        pharmacienRepository.save(pharmacien);

        return ActivationResponse.builder()
                .message("Compte pharmacien activé avec succès")
                .email(pharmacien.getEmail())
                .build();
    }
}
