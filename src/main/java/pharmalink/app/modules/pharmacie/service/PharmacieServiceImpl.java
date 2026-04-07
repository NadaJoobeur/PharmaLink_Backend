package pharmalink.app.modules.pharmacie.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.modules.pharmacie.dto.PharmacieRegisterRequest;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;
import pharmalink.app.modules.pharmacie.mapper.PharmacieMapper;
import pharmalink.app.modules.pharmacie.model.Pharmacie;
import pharmalink.app.modules.pharmacie.model.StatutPharmacie;
import pharmalink.app.modules.pharmacie.repo.PharmacieRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional
public class PharmacieServiceImpl implements PharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    @Override
    public PharmacieResponse register(PharmacieRegisterRequest request) {

        // 1. Vérifier si une demande existe déjà pour cet email
        if (pharmacieRepository.existsByOwnerEmail(request.getOwnerEmail())) {
            throw new RuntimeException(
                    "Une demande existe déjà pour cet email : " + request.getOwnerEmail()
            );
        }

        // 2. Créer l'entité sans chemins de fichiers
        Pharmacie pharmacie = buildPharmacie(request);

        // 3. Premier save pour obtenir l'id
        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);

        Path pharmacieDirectory = null;

        try {
            // 4. Créer le dossier storage/pharmacies/{id}
            pharmacieDirectory = createPharmacieDirectory(savedPharmacie.getId());

            // 5. Sauvegarder les fichiers dans ce dossier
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

            // 6. Mettre à jour les chemins
            savedPharmacie.setCheminCnopt(cheminCnopt);
            savedPharmacie.setCheminAutorisation(cheminAutorisation);

            // 7. Deuxième save
            Pharmacie updatedPharmacie = pharmacieRepository.save(savedPharmacie);

            // 8. Mapper vers DTO
            return pharmacieMapper.toResponse(updatedPharmacie);

        } catch (Exception e) {
            deleteDirectoryQuietly(pharmacieDirectory);
            throw new RuntimeException("Erreur lors de l'enregistrement de la demande pharmacie", e);
        }
    }

    private Pharmacie buildPharmacie(PharmacieRegisterRequest request) {
        Pharmacie pharmacie = new Pharmacie();

        // ── Informations pharmacie ────────────────────────────
        pharmacie.setNom(request.getNom());
        pharmacie.setTelephone(request.getTelephone());
        pharmacie.setHoraires(request.getHoraires());
        pharmacie.setEstOuvert(false);
        pharmacie.setEstValide(false);

        // ── Adresse ───────────────────────────────────────────
        pharmacie.setNumeroBatiment(request.getNumeroBatiment());
        pharmacie.setRue(request.getRue());
        pharmacie.setVille(request.getVille());
        pharmacie.setCodePostal(request.getCodePostal());
        pharmacie.setPays(request.getPays());

        // ── GPS ───────────────────────────────────────────────
        pharmacie.setLatitude(request.getLatitude());
        pharmacie.setLongitude(request.getLongitude());

        // ── Informations propriétaire ─────────────────────────
        pharmacie.setOwnerNom(request.getOwnerNom());
        pharmacie.setOwnerPrenom(request.getOwnerPrenom());
        pharmacie.setOwnerEmail(request.getOwnerEmail());
        pharmacie.setOwnerTelephone(request.getOwnerTelephone());

        // ── Workflow ──────────────────────────────────────────
        pharmacie.setStatut(StatutPharmacie.EN_ATTENTE);
        pharmacie.setEstValide(false);
        pharmacie.setMotifRefus(null);

        return pharmacie;
    }

    private Path createPharmacieDirectory(Long pharmacieId) throws IOException {
        Path directoryPath = Paths.get(uploadDir, "pharmacies", pharmacieId.toString())
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(directoryPath);
        return directoryPath;
    }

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

    private String buildFileName(String baseName, String extension) {
        if (StringUtils.hasText(extension)) {
            return baseName + "." + extension.toLowerCase();
        }
        return baseName;
    }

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
