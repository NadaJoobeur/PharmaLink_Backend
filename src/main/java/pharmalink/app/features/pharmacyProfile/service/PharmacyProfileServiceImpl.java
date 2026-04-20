package pharmalink.app.features.pharmacyProfile.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.accounts.model.Pharmacien;
import pharmalink.app.domain.accounts.repository.PharmacienRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacy.onboarding.dto.CompletePharmacyOnboardingRequest;
import pharmalink.app.features.pharmacy.onboarding.service.PharmacieDocumentStorageService;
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
    private final PharmacieDocumentStorageService pharmacieDocumentStorageService;

    @Override
    @Transactional(readOnly = true)
    // Charge la pharmacie du pharmacien connecte puis retourne son profil.
    public PharmacyProfileResponse getCurrentPharmacyProfile(String pharmacienEmail) {
        Pharmacien pharmacien = loadPharmacieOwner(pharmacienEmail);
        Pharmacie pharmacie = loadPharmacie(pharmacien);
        return pharmacyProfileMapper.toResponse(pharmacie);
    }

    @Override
    // Met a jour la pharmacie du pharmacien connecte puis retourne le profil mis a jour.
    public PharmacyProfileResponse updateCurrentPharmacyProfile(
            String pharmacienEmail,
            UpdatePharmacyProfileRequest request
    ) {
        Pharmacien pharmacien = loadPharmacieOwner(pharmacienEmail);
        Pharmacie pharmacie = loadPharmacie(pharmacien);

        pharmacyProfileMapper.updateEntity(pharmacie, request);

        Pharmacie updatedPharmacie = savePharmacie(pharmacie);
        return pharmacyProfileMapper.toResponse(updatedPharmacie);
    }

    @Override
    // Met a jour les documents justificatifs de la pharmacie du pharmacien connecte.
    public PharmacyProfileResponse uploadCurrentPharmacyDocuments(
            String pharmacienEmail,
            MultipartFile cnopt,
            MultipartFile autorisation
    ) {
        Pharmacien pharmacien = loadPharmacieOwner(pharmacienEmail);
        Pharmacie pharmacie = loadPharmacie(pharmacien);

        boolean hasCnopt = hasFile(cnopt);
        boolean hasAutorisation = hasFile(autorisation);

        if (!hasCnopt && !hasAutorisation) {
            throw new BadRequestException("Au moins un document justificatif est obligatoire");
        }

        if (hasCnopt) {
            pharmacie.setCheminCnopt(
                    pharmacieDocumentStorageService.store(pharmacie.getId(), cnopt, "cnopt")
            );
        }

        if (hasAutorisation) {
            pharmacie.setCheminAutorisation(
                    pharmacieDocumentStorageService.store(pharmacie.getId(), autorisation, "autorisation")
            );
        }

        Pharmacie updatedPharmacie = savePharmacie(pharmacie);
        return pharmacyProfileMapper.toResponse(updatedPharmacie);
    }

    @Override
    // Finalise le premier acces pharmacien en validant les champs et documents obligatoires.
    public PharmacyProfileResponse completeCurrentPharmacyOnboarding(
            String pharmacienEmail,
            CompletePharmacyOnboardingRequest request
    ) {
        Pharmacien pharmacien = loadPharmacieOwner(pharmacienEmail);
        Pharmacie pharmacie = loadPharmacie(pharmacien);

        pharmacyProfileMapper.updateEntity(pharmacie, request);
        applyOnboardingDocuments(pharmacie, request.getCnopt(), request.getAutorisation());

        Pharmacie updatedPharmacie = savePharmacie(pharmacie);
        return pharmacyProfileMapper.toResponse(updatedPharmacie);
    }

    // Charge le pharmacien connecte a partir de son email.
    private Pharmacien loadPharmacieOwner(String pharmacienEmail) {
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

    // Indique si un fichier multipart est exploitable.
    private boolean hasFile(MultipartFile file) {
        return file != null && !file.isEmpty();
    }

    // Applique les documents d onboarding en exigeant les pieces manquantes.
    private void applyOnboardingDocuments(
            Pharmacie pharmacie,
            MultipartFile cnopt,
            MultipartFile autorisation
    ) {
        boolean hasExistingCnopt = StringUtils.hasText(pharmacie.getCheminCnopt());
        boolean hasExistingAutorisation = StringUtils.hasText(pharmacie.getCheminAutorisation());
        boolean hasNewCnopt = hasFile(cnopt);
        boolean hasNewAutorisation = hasFile(autorisation);

        if (!hasExistingCnopt && !hasNewCnopt) {
            throw new BadRequestException("Le document CNOPT est obligatoire");
        }

        if (!hasExistingAutorisation && !hasNewAutorisation) {
            throw new BadRequestException("Le document d autorisation est obligatoire");
        }

        if (hasNewCnopt) {
            pharmacie.setCheminCnopt(
                    pharmacieDocumentStorageService.store(pharmacie.getId(), cnopt, "cnopt")
            );
        }

        if (hasNewAutorisation) {
            pharmacie.setCheminAutorisation(
                    pharmacieDocumentStorageService.store(pharmacie.getId(), autorisation, "autorisation")
            );
        }
    }
}
