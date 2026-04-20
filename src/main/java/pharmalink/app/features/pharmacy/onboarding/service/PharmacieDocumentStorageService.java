package pharmalink.app.features.pharmacy.onboarding.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.common.exception.BadRequestException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Stream;

// Centralise la sauvegarde physique des documents pharmacie.
@Service
public class PharmacieDocumentStorageService {

    private static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/jpg",
            "image/png"
    );

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    // Sauvegarde un document pharmacie et retourne son chemin relatif.
    public String store(Long pharmacieId, MultipartFile file, String baseName) {
        validateFile(file, baseName);

        Path pharmacieDirectory = createPharmacieDirectory(pharmacieId);

        try {
            deleteExistingVariant(pharmacieDirectory, baseName);

            String extension = resolveExtension(file);
            String fileName = buildFileName(baseName, extension);
            Path targetPath = pharmacieDirectory.resolve(fileName).normalize();

            if (!targetPath.startsWith(pharmacieDirectory)) {
                throw new BadRequestException("Chemin de fichier invalide");
            }

            file.transferTo(targetPath.toFile());

            return Paths.get("pharmacies", pharmacieId.toString(), fileName)
                    .toString()
                    .replace("\\", "/");

        } catch (IOException exception) {
            throw new RuntimeException("Erreur lors de la sauvegarde du fichier : " + baseName, exception);
        }
    }

    // Supprime silencieusement le dossier des documents d une pharmacie.
    public void deletePharmacyDirectoryQuietly(Long pharmacieId) {
        Path directoryPath = Paths.get(uploadDir, "pharmacies", pharmacieId.toString())
                .toAbsolutePath()
                .normalize();

        if (Files.notExists(directoryPath)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(directoryPath)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    // Valide le document avant la sauvegarde.
    private void validateFile(MultipartFile file, String baseName) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Fichier obligatoire manquant : " + baseName);
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Le document ne doit pas depasser 5 Mo");
        }

        String contentType = file.getContentType();

        if (!StringUtils.hasText(contentType) || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Seuls les formats PDF, JPG, JPEG et PNG sont acceptes");
        }
    }

    // Cree le dossier cible si necessaire.
    private Path createPharmacieDirectory(Long pharmacieId) {
        try {
            Path directoryPath = Paths.get(uploadDir, "pharmacies", pharmacieId.toString())
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(directoryPath);
            return directoryPath;
        } catch (IOException exception) {
            throw new RuntimeException("Impossible de creer le dossier des documents pharmacie", exception);
        }
    }

    // Remplace la version precedente du document si elle existe.
    private void deleteExistingVariant(Path pharmacieDirectory, String baseName) throws IOException {
        if (Files.notExists(pharmacieDirectory)) {
            return;
        }

        try (Stream<Path> paths = Files.list(pharmacieDirectory)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> {
                        String fileName = path.getFileName().toString();
                        return fileName.equals(baseName) || fileName.startsWith(baseName + ".");
                    })
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        }
    }

    // Resolut une extension exploitable.
    private String resolveExtension(MultipartFile file) {
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());

        if (StringUtils.hasText(extension)) {
            return extension.toLowerCase();
        }

        String contentType = file.getContentType();

        if ("application/pdf".equalsIgnoreCase(contentType)) {
            return "pdf";
        }

        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        }

        if ("image/jpeg".equalsIgnoreCase(contentType) || "image/jpg".equalsIgnoreCase(contentType)) {
            return "jpg";
        }

        return "bin";
    }

    // Construit un nom stable pour le document.
    private String buildFileName(String baseName, String extension) {
        return StringUtils.hasText(extension) ? baseName + "." + extension : baseName;
    }
}
