package pharmalink.app.features.myProfile.service;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;

// Charge une photo de profil stockee en local avec les controles de securite necessaires.
@Service
public class ProfilePhotoStorageService {

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    // Retourne le contenu HTTP d une photo de profil stockee localement.
    public ProfilePhotoContent loadProfilePhoto(String relativePhotoPath) {
        if (relativePhotoPath == null || relativePhotoPath.isBlank()) {
            throw new ResourceNotFoundException("Aucune photo de profil n'est disponible.");
        }

        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path photoPath = uploadRoot.resolve(relativePhotoPath).normalize();

        ensureWithinAllowedPhotoDirectories(uploadRoot, photoPath);

        if (Files.notExists(photoPath) || !Files.isRegularFile(photoPath)) {
            throw new ResourceNotFoundException("Photo de profil introuvable.");
        }

        return new ProfilePhotoContent(
                buildPhotoResource(photoPath),
                detectPhotoMediaType(photoPath),
                photoPath.getFileName().toString()
        );
    }

    // Construit une ressource lisible a partir du fichier photo.
    private Resource buildPhotoResource(Path photoPath) {
        try {
            Resource resource = new UrlResource(photoPath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Photo de profil introuvable.");
            }

            return resource;
        } catch (MalformedURLException exception) {
            throw new BadRequestException("Chemin de photo de profil invalide");
        }
    }

    // Retourne le type MIME de la photo de profil a servir.
    private MediaType detectPhotoMediaType(Path photoPath) {
        try {
            String contentType = Files.probeContentType(photoPath);

            if (contentType != null && !contentType.isBlank()) {
                return MediaType.parseMediaType(contentType);
            }
        } catch (IOException ignored) {
        }

        String fileName = photoPath.getFileName().toString().toLowerCase();

        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }

        if (fileName.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }

        return MediaType.IMAGE_JPEG;
    }

    // Autorise seulement les photos stockees dans users ou staff.
    private void ensureWithinAllowedPhotoDirectories(Path uploadRoot, Path photoPath) {
        Path usersRoot = uploadRoot.resolve("users").normalize();
        Path staffRoot = uploadRoot.resolve("staff").normalize();

        boolean allowed = photoPath.startsWith(usersRoot) || photoPath.startsWith(staffRoot);

        if (!allowed) {
            throw new BadRequestException("Chemin de photo de profil invalide");
        }
    }
}
