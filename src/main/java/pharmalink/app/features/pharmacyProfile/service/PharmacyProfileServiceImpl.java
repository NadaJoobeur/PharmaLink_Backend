package pharmalink.app.features.pharmacyProfile.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.accounts.model.Pharmacien;
import pharmalink.app.domain.accounts.repository.PharmacienRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacyProfile.dto.PharmacyProfileResponse;
import pharmalink.app.features.pharmacyProfile.dto.UpdatePharmacyProfileRequest;
import pharmalink.app.features.pharmacyProfile.mapper.PharmacyProfileMapper;

@Service
@RequiredArgsConstructor
@Transactional
// Porte la logique metier du profil pharmacie.
public class PharmacyProfileServiceImpl implements PharmacyProfileService {

    private final PharmacienRepository pharmacienRepository;
    private final PharmacieRepository pharmacieRepository;
    private final PharmacyProfileMapper pharmacyProfileMapper;

    @Override
    @Transactional(readOnly = true)
    // Charge la pharmacie du pharmacien connecte puis retourne son profil.
    public PharmacyProfileResponse getCurrentPharmacyProfile(String pharmacienEmail) {
        Pharmacien pharmacien = loadPharmacien(pharmacienEmail);
        Pharmacie pharmacie = loadPharmacie(pharmacien);
        return pharmacyProfileMapper.toResponse(pharmacie);
    }

    @Override
    // Met a jour la pharmacie du pharmacien connecte puis retourne le profil mis a jour.
    public PharmacyProfileResponse updateCurrentPharmacyProfile(
            String pharmacienEmail,
            UpdatePharmacyProfileRequest request
    ) {
        Pharmacien pharmacien = loadPharmacien(pharmacienEmail);
        Pharmacie pharmacie = loadPharmacie(pharmacien);

        pharmacyProfileMapper.updateEntity(pharmacie, request);

        Pharmacie updatedPharmacie = savePharmacie(pharmacie);
        return pharmacyProfileMapper.toResponse(updatedPharmacie);
    }

    // Charge le pharmacien connecte a partir de son email.
    private Pharmacien loadPharmacien(String pharmacienEmail) {
        return pharmacienRepository.findByEmail(pharmacienEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacien connecte introuvable avec l email : " + pharmacienEmail
                ));
    }

    // Retourne la pharmacie rattachee au pharmacien fourni.
    private Pharmacie loadPharmacie(Pharmacien pharmacien) {
        if (pharmacien.getPharmacie() == null || pharmacien.getPharmacie().getId() == null) {
            throw new ResourceNotFoundException("Aucune pharmacie rattachee au pharmacien connecte");
        }

        Long pharmacieId = pharmacien.getPharmacie().getId();

        return pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable avec l id : " + pharmacieId
                ));
    }

    // Sauvegarde la pharmacie modifiee puis retourne la version persistantee.
    private Pharmacie savePharmacie(Pharmacie pharmacie) {
        return pharmacieRepository.save(pharmacie);
    }
}
