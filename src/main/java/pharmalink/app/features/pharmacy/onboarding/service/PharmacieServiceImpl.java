package pharmalink.app.features.pharmacy.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.mapper.PharmacieMapper;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieRegisterRequest;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieResponse;

import java.util.Locale;

// Implemente la soumission initiale d'une demande pharmacie et de ses documents.
@Service
@RequiredArgsConstructor
@Transactional
public class PharmacieServiceImpl implements PharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;
    private final PharmacieDocumentStorageService pharmacieDocumentStorageService;
    private final UtilisateurRepository utilisateurRepository;

    @Override
    // Enregistre la pharmacie puis stocke les pieces justificatives associees.
    public PharmacieResponse register(PharmacieRegisterRequest request) {
        String normalizedOwnerEmail = normalizeEmail(request.getOwnerEmail());

        if (pharmacieRepository.existsByOwnerEmailIgnoreCase(normalizedOwnerEmail)) {
            throw new RuntimeException(
                    "Une demande existe deja pour cet email : " + normalizedOwnerEmail
            );
        }

        if (utilisateurRepository.existsByEmailIgnoreCase(normalizedOwnerEmail)) {
            throw new BadRequestException("Un utilisateur existe deja avec cet email proprietaire");
        }

        Pharmacie pharmacie = buildPharmacie(request, normalizedOwnerEmail);
        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);

        try {
            String cheminCnopt = pharmacieDocumentStorageService.store(
                    savedPharmacie.getId(),
                    request.getCnopt(),
                    "cnopt"
            );

            String cheminAutorisation = pharmacieDocumentStorageService.store(
                    savedPharmacie.getId(),
                    request.getAutorisation(),
                    "autorisation"
            );

            savedPharmacie.setCheminCnopt(cheminCnopt);
            savedPharmacie.setCheminAutorisation(cheminAutorisation);

            Pharmacie updatedPharmacie = pharmacieRepository.save(savedPharmacie);
            return pharmacieMapper.toResponse(updatedPharmacie);

        } catch (Exception exception) {
            pharmacieDocumentStorageService.deletePharmacyDirectoryQuietly(savedPharmacie.getId());
            throw new RuntimeException("Erreur lors de l'enregistrement de la demande pharmacie", exception);
        }
    }

    // Prepare l entite pharmacie avant son premier enregistrement.
    private Pharmacie buildPharmacie(PharmacieRegisterRequest request, String normalizedOwnerEmail) {
        Pharmacie pharmacie = new Pharmacie();

        pharmacie.setNom(request.getNom());
        pharmacie.setTelephone(request.getTelephone());
        pharmacie.setHoraires(request.getHoraires());

        pharmacie.setNumeroBatiment(request.getNumeroBatiment());
        pharmacie.setRue(request.getRue());
        pharmacie.setVille(request.getVille());
        pharmacie.setCodePostal(request.getCodePostal());
        pharmacie.setPays(request.getPays());

        pharmacie.setLatitude(request.getLatitude());
        pharmacie.setLongitude(request.getLongitude());

        pharmacie.setOwnerNom(request.getOwnerNom());
        pharmacie.setOwnerPrenom(request.getOwnerPrenom());
        pharmacie.setOwnerEmail(normalizedOwnerEmail);
        pharmacie.setOwnerTelephone(request.getOwnerTelephone());

        pharmacie.setStatut(StatutPharmacie.EN_ATTENTE);
        pharmacie.setDateEnvoiLienActivation(null);
        pharmacie.setMotifRefus(null);

        return pharmacie;
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
