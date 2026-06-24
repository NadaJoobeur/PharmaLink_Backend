package pharmalink.app.features.ordonnances.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.ordonnances.model.MedicamentExtrait;
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.domain.ordonnances.model.StatutOrdonnance;
import pharmalink.app.domain.ordonnances.repository.OrdonnanceRepository;
import pharmalink.app.features.ocr.client.OcrClient;
import pharmalink.app.features.ocr.client.OcrClientException;
import pharmalink.app.features.ocr.dto.OcrExtractResponse;
import pharmalink.app.features.ocr.dto.OcrMedicationItem;
import pharmalink.app.features.ordonnances.dto.OrdonnanceResponse;
import pharmalink.app.features.ordonnances.mapper.OrdonnanceMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
@Slf4j
// Cette classe gere l'upload et l'extraction des ordonnances.
public class OrdonnanceServiceImpl implements OrdonnanceService {

    private final OrdonnanceRepository ordonnanceRepository;
    private final MedicamentRepository medicationRepository;
    private final CurrentUserService currentUserService;
    private final OrdonnanceMapper ordonnanceMapper;
    private final OcrClient ocrClient;

    @Value("${app.upload.dir:storage}")
    private String uploadBaseDirectory;

    @Override
    @Transactional
    // Cette methode cree une ordonnance a partir d'un fichier ou d'une URL.
    public OrdonnanceResponse createOrdonnance(MultipartFile imageFile, String imageUrl) {
        var patient = currentUserService.getAuthenticatedPatient();
        String resolvedImageUrl = resolveImageUrl(imageFile, imageUrl, patient.getId());

        Ordonnance ordonnance = new Ordonnance();
        ordonnance.setPatient(patient);
        ordonnance.setImageUrl(resolvedImageUrl);
        ordonnance.setStatus(StatutOrdonnance.UPLOADED);

        Ordonnance savedOrdonnance = ordonnanceRepository.save(ordonnance);
        return ordonnanceMapper.toResponse(savedOrdonnance);
    }

    @Override
    @Transactional
    // Cette methode cree une ordonnance a partir d'une URL uniquement.
    public OrdonnanceResponse createOrdonnanceFromUrl(String imageUrl) {
        return createOrdonnance(null, imageUrl);
    }

    @Override
    @Transactional
    // Cette methode lance la vraie extraction OCR pour une ordonnance du patient.
    public OrdonnanceResponse extract(String ordonnanceId) {
        var patient = currentUserService.getAuthenticatedPatient();
        Long parsedOrdonnanceId = parseIdentifier(ordonnanceId, "id");

        Ordonnance ordonnance = ordonnanceRepository
                .findByIdAndPatientIdWithDetails(parsedOrdonnanceId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Ordonnance not found with id: " + ordonnanceId));

        ordonnance.setStatus(StatutOrdonnance.PROCESSING);
        ordonnance.setExtractedText(null);
        ordonnance.getMedicamentExtraits().clear();
        ordonnanceRepository.save(ordonnance);

        try {
            Path imagePath = resolveStoredOrdonnancePath(ordonnance.getImageUrl());
            byte[] imageBytes = readOrdonnanceBytes(imagePath);
            String contentType = detectOrdonnanceContentType(imagePath);

            OcrExtractResponse ocrResponse = ocrClient.extractPrescription(
                    imageBytes,
                    imagePath.getFileName().toString(),
                    contentType
            );

            for (OcrMedicationItem item : resolveOcrItems(ocrResponse)) {
                String detectedName = normalizeTextValue(item.getName());
                String detectedDosage = normalizeTextValue(item.getDosage());

                if (detectedName == null) {
                    continue;
                }

                MedicamentExtrait extractedMedicament = new MedicamentExtrait();
                extractedMedicament.setDetectedName(detectedName);
                extractedMedicament.setDetectedDosage(detectedDosage);
                extractedMedicament.setConfidence(0D);

                Medicament matchedMedication = findMedicationCandidate(detectedName);
                extractedMedicament.setMedicament(matchedMedication);

                ordonnance.addMedicamentExtrait(extractedMedicament);
            }

            ordonnance.setExtractedText(buildExtractedText(ordonnance.getMedicamentExtraits()));
            ordonnance.setStatus(StatutOrdonnance.PROCESSED);

            Ordonnance savedOrdonnance = ordonnanceRepository.save(ordonnance);
            return ordonnanceMapper.toResponse(savedOrdonnance);
        } catch (OcrClientException exception) {
            log.warn(
                    "Echec OCR pour l'ordonnance {} du patient {}",
                    ordonnance.getId(),
                    patient.getId(),
                    exception
            );
            markAsError(ordonnance);

            throw new OcrClientException(
                    resolveOcrFailureMessage(exception),
                    exception
            );
        } catch (RuntimeException exception) {
            log.error(
                    "Echec inattendu pendant l'extraction de l'ordonnance {} du patient {}",
                    ordonnance.getId(),
                    patient.getId(),
                    exception
            );
            markAsError(ordonnance);
            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public OrdonnanceImageContent getImage(String ordonnanceId) {
        var patient = currentUserService.getAuthenticatedPatient();
        Long parsedOrdonnanceId = parseIdentifier(ordonnanceId, "id");

        Ordonnance ordonnance = ordonnanceRepository
                .findByIdAndPatientIdWithDetails(parsedOrdonnanceId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Ordonnance not found with id: " + ordonnanceId));

        if (ordonnance.getImageUrl() == null || ordonnance.getImageUrl().isBlank()) {
            throw new ResourceNotFoundException("Aucune image d'ordonnance n'est disponible.");
        }

        Path imagePath = resolveStoredOrdonnancePath(ordonnance.getImageUrl());

        return new OrdonnanceImageContent(
                new FileSystemResource(imagePath),
                MediaType.parseMediaType(detectOrdonnanceContentType(imagePath)),
                buildOrdonnanceFileName(ordonnance.getId(), imagePath)
        );
    }

    // Cette methode resout l'image d'entree a persister.
    private String resolveImageUrl(MultipartFile imageFile, String imageUrl, Long patientId) {
        boolean hasFile = imageFile != null && !imageFile.isEmpty();
        boolean hasImageUrl = imageUrl != null && !imageUrl.isBlank();

        if (!hasFile && !hasImageUrl) {
            throw new BadRequestException("Either imageFile or imageUrl is required");
        }

        if (hasFile) {
            return storeImageFile(imageFile, patientId);
        }

        return imageUrl.trim();
    }

    // Cette methode stocke le fichier image dans le dossier ordonnances.
    private String storeImageFile(MultipartFile imageFile, Long patientId) {
        String originalFilename = imageFile.getOriginalFilename();
        String extension = extractExtension(originalFilename);

        Path targetDirectory = Paths.get(uploadBaseDirectory, "ordonnances", String.valueOf(patientId));
        String generatedFileName = UUID.randomUUID() + extension;
        Path targetFilePath = targetDirectory.resolve(generatedFileName);

        try {
            Files.createDirectories(targetDirectory);
            imageFile.transferTo(targetFilePath);
        } catch (IOException exception) {
            throw new BadRequestException("Unable to store ordonnance image file");
        }

        return Paths.get("ordonnances", String.valueOf(patientId), generatedFileName)
                .toString()
                .replace("\\", "/");
    }

    // Cette methode extrait l'extension du nom de fichier.
    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return ".bin";
        }

        return filename.substring(filename.lastIndexOf('.'));
    }

    // Cette methode convertit un identifiant texte en Long.
    private Long parseIdentifier(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }

        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            throw new BadRequestException(fieldName + " must be a valid numeric identifier");
        }
    }

    // Cette methode resout le chemin local de l'image stockee.
    private Path resolveStoredOrdonnancePath(String storedImageUrl) {
        if (storedImageUrl == null || storedImageUrl.isBlank()) {
            throw new ResourceNotFoundException("Aucune image d'ordonnance n'est disponible.");
        }

        String normalized = storedImageUrl.trim().replace("\\", "/");

        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            throw new BadRequestException("Les ordonnances distantes ne sont pas supportees.");
        }

        if (normalized.startsWith("/uploads/")) {
            normalized = normalized.substring("/uploads/".length());
        } else if (normalized.startsWith("uploads/")) {
            normalized = normalized.substring("uploads/".length());
        } else if (normalized.startsWith("storage/")) {
            normalized = normalized.substring("storage/".length());
        }

        Path uploadRoot = Paths.get(uploadBaseDirectory).toAbsolutePath().normalize();
        Path ordonnancesRoot = uploadRoot.resolve("ordonnances").normalize();
        Path ordonnancePath = uploadRoot.resolve(normalized).normalize();

        if (!ordonnancePath.startsWith(ordonnancesRoot)) {
            throw new BadRequestException("Chemin d'ordonnance invalide.");
        }

        if (Files.notExists(ordonnancePath) || !Files.isRegularFile(ordonnancePath)) {
            throw new ResourceNotFoundException("Le fichier d'ordonnance est introuvable.");
        }

        return ordonnancePath;
    }

    // Cette methode lit le contenu binaire de l'image.
    private byte[] readOrdonnanceBytes(Path imagePath) {
        try {
            return Files.readAllBytes(imagePath);
        } catch (IOException exception) {
            throw new BadRequestException("Impossible de lire le fichier d'ordonnance.");
        }
    }

    // Cette methode detecte le type MIME de l'image stockee.
    private String detectOrdonnanceContentType(Path imagePath) {
        try {
            String contentType = Files.probeContentType(imagePath);

            if (contentType != null && !contentType.isBlank()) {
                return contentType;
            }
        } catch (IOException ignored) {
        }

        String filename = imagePath.getFileName().toString().toLowerCase(Locale.ROOT);

        if (filename.endsWith(".png")) {
            return MediaType.IMAGE_PNG_VALUE;
        }

        if (filename.endsWith(".webp")) {
            return "image/webp";
        }

        if (filename.endsWith(".gif")) {
            return MediaType.IMAGE_GIF_VALUE;
        }

        return MediaType.IMAGE_JPEG_VALUE;
    }

    private String buildOrdonnanceFileName(Long ordonnanceId, Path imagePath) {
        String fileName = imagePath.getFileName().toString();
        int extensionIndex = fileName.lastIndexOf('.');
        String extension = extensionIndex >= 0 ? fileName.substring(extensionIndex).toLowerCase(Locale.ROOT) : ".jpg";
        return "ordonnance-" + ordonnanceId + extension;
    }

    // Cette methode reconstruit un texte simple a partir des lignes OCR.
    private String buildExtractedText(List<MedicamentExtrait> extractedMedications) {
        return extractedMedications.stream()
                .map(item -> {
                    String dosage = item.getDetectedDosage();
                    if (dosage == null || dosage.isBlank()) {
                        return item.getDetectedName();
                    }
                    return item.getDetectedName() + " " + dosage.trim();
                })
                .filter(value -> value != null && !value.isBlank())
                .reduce((left, right) -> left + " | " + right)
                .orElse("");
    }

    // Cette methode tente un matching exact minimal sur le nom commercial.
    private Medicament findMedicationCandidate(String detectedName) {
        String normalizedDetectedName = normalizeMedicationKey(detectedName);

        if (normalizedDetectedName == null) {
            return null;
        }

        return medicationRepository.findAll()
                .stream()
                .filter(medication -> normalizedDetectedName.equals(
                        normalizeMedicationKey(medication.getNomCommercial())
                ))
                .findFirst()
                .orElse(null);
    }

    // Cette methode normalise une valeur texte simple.
    private String normalizeTextValue(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    // Cette methode normalise un nom pour comparaison.
    private String normalizeMedicationKey(String value) {
        String normalized = normalizeTextValue(value);

        if (normalized == null) {
            return null;
        }

        String withoutAccents = Normalizer.normalize(normalized, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        return withoutAccents
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    // Cette methode rend la reponse OCR safe meme si le corps est partiel.
    private List<OcrMedicationItem> resolveOcrItems(OcrExtractResponse ocrResponse) {
        if (ocrResponse == null) {
            throw new OcrClientException("Le service OCR a retourne une reponse vide.");
        }

        return ocrResponse.getMedications() == null ? List.of() : ocrResponse.getMedications();
    }

    // Cette methode marque proprement l'ordonnance en erreur.
    private void markAsError(Ordonnance ordonnance) {
        ordonnance.setStatus(StatutOrdonnance.ERROR);
        ordonnance.setExtractedText(null);
        ordonnance.getMedicamentExtraits().clear();
        ordonnanceRepository.save(ordonnance);
    }

    private String resolveOcrFailureMessage(OcrClientException exception) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "Impossible d'analyser l'ordonnance pour le moment.";
        }

        String normalized = message.toLowerCase(Locale.ROOT);

        if (normalized.contains("bad credentials") || normalized.contains("unauthorized")) {
            return "Le service OCR est indisponible a cause d'un probleme d'authentification du provider.";
        }

        if (normalized.contains("connection refused")
                || normalized.contains("failed to connect")
                || normalized.contains("impossible d'executer l'appel ocr")) {
            return "Le service OCR est indisponible ou inaccessible pour le moment.";
        }

        return "Impossible d'analyser l'ordonnance pour le moment. Verifiez la lisibilite de l'image puis reessayez.";
    }
}
