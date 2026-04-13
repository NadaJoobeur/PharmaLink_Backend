package pharmalink.app.features.pharmacies.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.features.pharmacies.model.Pharmacie;
import pharmalink.app.features.pharmacies.model.StatutPharmacie;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacienActivationRequest;
import pharmalink.app.features.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.users.model.Pharmacien;
import pharmalink.app.features.users.repository.PharmacienRepository;
import pharmalink.app.shared.jwt.JwtUtil;
// Ce fichier gÃ¨re l'activation finale du compte pharmacien.
// Quand l'activation rÃ©ussit, la pharmacie passe au statut ACTIVE.
@Service
@RequiredArgsConstructor
@Transactional
// Implemente l'activation du pharmacien apres validation de la pharmacie.
public class PharmacienActivationServiceImpl implements PharmacienActivationService {

    private final JwtUtil jwtUtil;
    private final PharmacieRepository pharmacieRepository;
    private final PharmacienRepository pharmacienRepository;
    private final PasswordEncoder passwordEncoder;

    // Cette mÃ©thode valide le token d'activation puis crÃ©e le pharmacien.
    // Elle bascule ensuite la pharmacie de APPROUVEE vers ACTIVE.
    @Override
// Verifie le token puis cree le compte pharmacien et active la pharmacie.
    public PharmacienActivationResponse activatePharmacien(PharmacienActivationRequest request) {
        String token = request.getToken();

        if (!jwtUtil.isPharmacyActivationToken(token)) {
            throw new RuntimeException("Token d'activation invalide");
        }

        String email = jwtUtil.extractEmail(token);
        Long pharmacieId = jwtUtil.extractPharmacieId(token);

        if (!jwtUtil.isTokenValid(token, email)) {
            throw new RuntimeException("Token d'activation expirÃ© ou invalide");
        }

        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + pharmacieId)
                );

        if (pharmacie.getStatut() != StatutPharmacie.APPROUVEE) {
            throw new RuntimeException("Cette pharmacie n'est pas encore approuvÃ©e");
        }

        if (!pharmacie.getOwnerEmail().equalsIgnoreCase(email)) {
            throw new RuntimeException("Le token ne correspond pas au propriÃ©taire de cette pharmacie");
        }

        if (pharmacienRepository.existsByPharmacieId(pharmacie.getId())) {
            throw new RuntimeException("Un pharmacien existe dÃ©jÃ  pour cette pharmacie");
        }

        if (pharmacienRepository.existsByEmail(email)) {
            throw new RuntimeException("Le compte pharmacien est dÃ©jÃ  activÃ© pour cet email");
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

        pharmacie.setStatut(StatutPharmacie.ACTIVE);
        pharmacieRepository.save(pharmacie);

        return PharmacienActivationResponse.builder()
                .message("Compte pharmacien activÃ© avec succÃ¨s")
                .email(pharmacien.getEmail())
                .build();
    }
}
