package pharmalink.app.features.pharmacy.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.pharmacies.mapper.PharmacieMapper;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieRegisterRequest;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieResponse;

// Implemente la soumission initiale d'une demande pharmacie et de ses documents.
@Service
@RequiredArgsConstructor
@Transactional
public class PharmacieServiceImpl implements PharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;
    private final PharmacieDocumentStorageService pharmacieDocumentStorageService;

    @Override
    // Enregistre la pharmacie puis stocke les pieces justificatives associees.
    public PharmacieResponse register(PharmacieRegisterRequest request) {
        if (pharmacieRepository.existsByOwnerEmail(request.getOwnerEmail())) {
            throw new RuntimeException(
                    "Une demande existe deja pour cet email : " + request.getOwnerEmail()
            );
        }

        Pharmacie pharmacie = buildPharmacie(request);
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
    private Pharmacie buildPharmacie(PharmacieRegisterRequest request) {
        Pharmacie pharmacie = new Pharmacie();

        pharmacie.setNom(request.getNom());
        pharmacie.setTelephone(request.getTelephone());
        pharmacie.setHoraires(request.getHoraires());
        pharmacie.setEstOuvert(false);

        pharmacie.setNumeroBatiment(request.getNumeroBatiment());
        pharmacie.setRue(request.getRue());
        pharmacie.setVille(request.getVille());
        pharmacie.setCodePostal(request.getCodePostal());
        pharmacie.setPays(request.getPays());

        pharmacie.setLatitude(request.getLatitude());
        pharmacie.setLongitude(request.getLongitude());

        pharmacie.setOwnerNom(request.getOwnerNom());
        pharmacie.setOwnerPrenom(request.getOwnerPrenom());
        pharmacie.setOwnerEmail(request.getOwnerEmail());
        pharmacie.setOwnerTelephone(request.getOwnerTelephone());

        pharmacie.setStatut(StatutPharmacie.EN_ATTENTE);
        pharmacie.setDateEnvoiLienActivation(null);
        pharmacie.setMotifRefus(null);

        return pharmacie;
    }
}
