package pharmalink.app.features.pharmacies.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import pharmalink.app.features.pharmacies.mapper.PharmacieMapper;
import pharmalink.app.features.pharmacies.model.Pharmacie;
import pharmalink.app.features.pharmacies.model.StatutPharmacie;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieRegisterRequest;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieResponse;
import pharmalink.app.features.pharmacies.repository.PharmacieRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Stream;

// Ce fichier gÃ¨re la soumission initiale d'une demande pharmacie.
// Il crÃ©e la pharmacie en attente et stocke les piÃ¨ces justificatives.
@Service
@RequiredArgsConstructor
@Transactional
// Implemente la soumission initiale d'une demande pharmacie et de ses documents.
public class PharmacieServiceImpl implements PharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    // Cette mÃ©thode enregistre une nouvelle demande pharmacie.
    // Elle crÃ©e d'abord la pharmacie puis sauvegarde les fichiers dans le dossier dÃ©diÃ©.
    @Override
// Enregistre la pharmacie puis stocke les pieces justificatives associees.
    public PharmacieResponse register(PharmacieRegisterRequest request) {
        if (pharmacieRepository.existsByOwnerEmail(request.getOwnerEmail())) {
            throw new RuntimeException(
                    "Une demande existe dÃ©jÃ  pour cet email : " + request.getOwnerEmail()
            );
        }

        Pharmacie pharmacie = buildPharmacie(request);
        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);

        Path pharmacieDirectory = null;

        try {
            pharmacieDirectory = createPharmacieDirectory(savedPharmacie.getId());

            String cheminCnopt = saveFile(
                    request.getCnopt(),
                    pharmacieDirectory,
                    savedPharmacie.getId(),
                    "cnopt"
            );

            String cheminAutorisation = saveFile(
                    request.getAutorisation(),
                    pharmacieDirectory,
                    savedPharmacie.getId(),
                    "autorisation"
            );

            savedPharmacie.setCheminCnopt(cheminCnopt);
            savedPharmacie.setCheminAutorisation(cheminAutorisation);

            Pharmacie updatedPharmacie = pharmacieRepository.save(savedPharmacie);
            return pharmacieMapper.toResponse(updatedPharmacie);

        } catch (Exception e) {
            deleteDirectoryQuietly(pharmacieDirectory);
            throw new RuntimeException("Erreur lors de l'enregistrement de la demande pharmacie", e);
        }
    }

    // Cette mÃ©thode prÃ©pare l'entitÃ© pharmacie avant son premier enregistrement.
    // Elle initialise le workflow Ã  EN_ATTENTE sans date d'envoi d'invitation.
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

    // Cette mÃ©thode crÃ©e le dossier physique de la pharmacie.
    // Elle garantit que les documents sont rangÃ©s par identifiant.
    private Path createPharmacieDirectory(Long pharmacieId) throws IOException {
        Path directoryPath = Paths.get(uploadDir, "pharmacies", pharmacieId.toString())
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(directoryPath);
        return directoryPath;
    }

    // Cette mÃ©thode sauvegarde un fichier dans le dossier de la pharmacie.
    // Elle protÃ¨ge aussi contre les chemins invalides.
    private String saveFile(MultipartFile file, Path pharmacieDirectory, Long pharmacieId, String baseName) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Fichier obligatoire manquant : " + baseName);
        }

        try {
            String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
            String fileName = buildFileName(baseName, extension);

            Path targetPath = pharmacieDirectory.resolve(fileName).normalize();

            if (!targetPath.startsWith(pharmacieDirectory)) {
                throw new RuntimeException("Chemin de fichier invalide");
            }

            file.transferTo(targetPath.toFile());

            return Paths.get("pharmacies", pharmacieId.toString(), fileName)
                    .toString()
                    .replace("\\", "/");

        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de la sauvegarde du fichier : " + baseName, e);
        }
    }

    // Cette mÃ©thode fabrique un nom de fichier simple et stable.
    // Elle conserve l'extension si elle existe.
    private String buildFileName(String baseName, String extension) {
        if (StringUtils.hasText(extension)) {
            return baseName + "." + extension.toLowerCase();
        }
        return baseName;
    }

    // Cette mÃ©thode supprime silencieusement le dossier crÃ©Ã© en cas d'Ã©chec.
    // Elle Ã©vite de laisser des fichiers orphelins sur le disque.
    private void deleteDirectoryQuietly(Path directoryPath) {
        if (directoryPath == null || Files.notExists(directoryPath)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(directoryPath)) {
            paths.sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }
}
