package pharmalink.app.features.staffProfile.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.accounts.model.Role;
import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.domain.accounts.repository.UtilisateurRepository;
import pharmalink.app.features.auth.validation.PasswordRules;
import pharmalink.app.features.staffProfile.dto.ChangePasswordRequest;
import pharmalink.app.features.staffProfile.dto.staffProfileResponse;
import pharmalink.app.features.staffProfile.dto.UpdateStaffProfileRequest;
import pharmalink.app.features.staffProfile.mapper.StaffProfileMapper;

// Gere la logique metier du profil personnel pour les comptes staff connectes.
@Service
@RequiredArgsConstructor
@Transactional
public class staffProfileServiceImpl implements staffProfileService {

    private static final long MAX_PROFILE_PHOTO_SIZE = 5L * 1024L * 1024L;

    private final UtilisateurRepository utilisateurRepository;
    private final StaffProfileMapper staffProfileMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    // Retourne les informations personnelles du membre du staff connecte.
    @Override
    @Transactional(readOnly = true)
    public staffProfileResponse getCurrentStaffProfile(String email) {
        Utilisateur utilisateur = loadStaffUser(email);
        return staffProfileMapper.toResponse(utilisateur);
    }

    // Met a jour les informations personnelles modifiables du membre du staff connecte.
    @Override
    public staffProfileResponse updateCurrentStaffProfile(String email, UpdateStaffProfileRequest request) {
        Utilisateur utilisateur = loadStaffUser(email);
        staffProfileMapper.updateEntity(utilisateur, request);
        Utilisateur savedUtilisateur = utilisateurRepository.save(utilisateur);
        return staffProfileMapper.toResponse(savedUtilisateur);
    }

    // Change le mot de passe du membre du staff connecte apres verification metier.
    @Override
    public void changePassword(String email, ChangePasswordRequest request) {
        Utilisateur utilisateur = loadStaffUser(email);

        if (!passwordEncoder.matches(request.currentPassword(), utilisateur.getPassword())) {
            throw new BadRequestException("Le mot de passe actuel est incorrect");
        }

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BadRequestException("La confirmation du mot de passe ne correspond pas");
        }

        if (passwordEncoder.matches(request.newPassword(), utilisateur.getPassword())) {
            throw new BadRequestException("Le nouveau mot de passe doit etre different du mot de passe actuel");
        }

        if (!request.newPassword().matches(PasswordRules.REGEX)) {
            throw new BadRequestException(PasswordRules.MESSAGE);
        }

        utilisateur.setPassword(passwordEncoder.encode(request.newPassword()));
        utilisateurRepository.save(utilisateur);
    }

    // Remplace ou ajoute la photo de profil du membre du staff connecte.
    @Override
    public staffProfileResponse updateProfilePhoto(String email, MultipartFile file) {
        Utilisateur utilisateur = loadStaffUser(email);
        validateProfilePhoto(file);

        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path staffRoot = uploadRoot.resolve("staff").normalize();
        Path staffDirectory = staffRoot.resolve(utilisateur.getId().toString()).normalize();

        ensureWithinDirectory(staffRoot, staffDirectory);
        createDirectories(staffDirectory);

        String extension = resolvePhotoExtension(file);
        String newRelativePath = Paths.get("staff", utilisateur.getId().toString(), "profile." + extension)
                .toString()
                .replace("\\", "/");

        Path targetPath = uploadRoot.resolve(newRelativePath).normalize();
        ensureWithinDirectory(uploadRoot, targetPath);

        saveProfilePhoto(file, targetPath);
        deletePreviousPhotoIfNeeded(utilisateur.getPhotoPath(), newRelativePath, uploadRoot, staffRoot);

        utilisateur.setPhotoPath(newRelativePath);
        Utilisateur savedUtilisateur = utilisateurRepository.save(utilisateur);

        return staffProfileMapper.toResponse(savedUtilisateur);
    }

    // Charge un utilisateur staff par email et verifie qu il appartient bien au personnel.
    private Utilisateur loadStaffUser(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur connecte introuvable avec l email : " + email));

        if (utilisateur.getRole() != Role.PHARMACIEN && utilisateur.getRole() != Role.ASSISTANT) {
            throw new UnauthorizedException("Profil staff reserve aux pharmaciens et assistants");
        }

        return utilisateur;
    }

    // Verifie que le fichier fourni est bien une image exploitable pour la photo de profil.
    private void validateProfilePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("La photo de profil est obligatoire");
        }

        if (file.getSize() > MAX_PROFILE_PHOTO_SIZE) {
            throw new BadRequestException("La photo de profil ne doit pas depasser 5 Mo");
        }

        String contentType = file.getContentType();

        if (!MediaType.IMAGE_JPEG_VALUE.equals(contentType)
                && !MediaType.IMAGE_PNG_VALUE.equals(contentType)
                && !"image/webp".equals(contentType)) {
            throw new BadRequestException("Seuls les formats JPG, PNG et WEBP sont acceptes");
        }
    }

    // Retourne l extension du fichier image a partir de son type MIME.
    private String resolvePhotoExtension(MultipartFile file) {
        String contentType = file.getContentType();

        if (MediaType.IMAGE_PNG_VALUE.equals(contentType)) {
            return "png";
        }

        if ("image/webp".equals(contentType)) {
            return "webp";
        }

        return "jpg";
    }

    // Cree le dossier de stockage de la photo s il n existe pas encore.
    private void createDirectories(Path directoryPath) {
        try {
            Files.createDirectories(directoryPath);
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de la creation du dossier de photo de profil", e);
        }
    }

    // Sauvegarde physiquement la photo de profil sur le disque local.
    private void saveProfilePhoto(MultipartFile file, Path targetPath) {
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de la sauvegarde de la photo de profil", e);
        }
    }

    // Supprime l ancienne photo si elle existe et qu elle differe de la nouvelle.
    private void deletePreviousPhotoIfNeeded(String oldRelativePath, String newRelativePath, Path uploadRoot, Path staffRoot) {
        if (oldRelativePath == null || oldRelativePath.isBlank() || oldRelativePath.equals(newRelativePath)) {
            return;
        }

        Path oldPath = uploadRoot.resolve(oldRelativePath).normalize();

        if (!oldPath.startsWith(staffRoot)) {
            return;
        }

        try {
            Files.deleteIfExists(oldPath);
        } catch (IOException ignored) {
        }
    }

    // Verifie qu un chemin reste bien dans le dossier de stockage autorise.
    private void ensureWithinDirectory(Path rootPath, Path targetPath) {
        if (!targetPath.startsWith(rootPath)) {
            throw new BadRequestException("Chemin de fichier invalide");
        }
    }
}
