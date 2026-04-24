package pharmalink.app.features.pharmacy.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.repository.PharmacienRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationRequest;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacienActivationResponse;
import pharmalink.app.shared.jwt.JwtUtil;

// Ce fichier gere l'activation finale du compte pharmacien.
// Quand l'activation reussit, la pharmacie passe au statut ACTIVE.
@Service
@RequiredArgsConstructor
@Transactional
// Implemente l'activation du pharmacien apres validation de la pharmacie.
public class PharmacienActivationServiceImpl implements PharmacienActivationService {

    private final JwtUtil jwtUtil;
    private final PharmacieRepository pharmacieRepository;
    private final PharmacienRepository pharmacienRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    // Verifie le token puis active le compte pharmacien existant et la pharmacie.
    public PharmacienActivationResponse activatePharmacien(PharmacienActivationRequest request) {
        String token = request.getToken();

        if (!jwtUtil.isPharmacyActivationToken(token)) {
            throw new RuntimeException("Token d'activation invalide");
        }

        String email = jwtUtil.extractEmail(token);
        Long pharmacieId = jwtUtil.extractPharmacieId(token);

        if (!jwtUtil.isTokenValid(token, email)) {
            throw new RuntimeException("Token d'activation expire ou invalide");
        }

        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + pharmacieId)
                );

        if (pharmacie.getStatut() != StatutPharmacie.APPROUVEE) {
            throw new RuntimeException("Cette pharmacie n'est pas encore approuvee");
        }

        if (!pharmacie.getOwnerEmail().equalsIgnoreCase(email)) {
            throw new RuntimeException("Le token ne correspond pas au proprietaire de cette pharmacie");
        }

        Pharmacien pharmacien = pharmacienRepository.findByPharmacieId(pharmacie.getId())
                .orElseThrow(() -> new RuntimeException("Le compte pharmacien en attente est introuvable"));

        if (!pharmacien.getEmail().equalsIgnoreCase(email)) {
            throw new RuntimeException("Le compte pharmacien en attente ne correspond pas a cet email");
        }

        if (pharmacien.getStatut() != StatutUtilisateur.INACTIF) {
            throw new RuntimeException("Le compte pharmacien n'est plus en attente d'activation");
        }

        pharmacien.setPassword(passwordEncoder.encode(request.getPassword()));
        pharmacien.setStatut(StatutUtilisateur.ACTIF);
        pharmacien.setSuspendedByPharmacy(Boolean.FALSE);
        pharmacien.setStatutAvantSuspensionPharmacie(null);

        pharmacienRepository.save(pharmacien);

        pharmacie.setStatut(StatutPharmacie.ACTIVE);
        pharmacieRepository.save(pharmacie);

        return PharmacienActivationResponse.builder()
                .message("Compte pharmacien active avec succes")
                .email(pharmacien.getEmail())
                .build();
    }
}
