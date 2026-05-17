package pharmalink.app.features.ordonnances.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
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
import pharmalink.app.features.ordonnances.dto.OrdonnanceResponse;
import pharmalink.app.features.ordonnances.mapper.OrdonnanceMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements ordonnance upload and extraction use cases.
public class OrdonnanceServiceImpl implements OrdonnanceService {

    private final OrdonnanceRepository ordonnanceRepository;
    private final MedicamentRepository medicationRepository;
    private final CurrentUserService currentUserService;
    private final OrdonnanceMapper ordonnanceMapper;

    @Value("${app.upload.dir:storage}")
    private String uploadBaseDirectory;

    @Override
    @Transactional
// Creates an ordonnance from multipart payload with file or URL fallback.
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
// Creates an ordonnance from URL-only request payload.
    public OrdonnanceResponse createOrdonnanceFromUrl(String imageUrl) {
        return createOrdonnance(null, imageUrl);
    }

    @Override
    @Transactional
// Performs deterministic placeholder extraction for uploaded ordonnance.
    public OrdonnanceResponse extract(String ordonnanceId) {
        var patient = currentUserService.getAuthenticatedPatient();
        Long parsedOrdonnanceId = parseIdentifier(ordonnanceId, "id");

        Ordonnance ordonnance = ordonnanceRepository
                .findByIdAndPatientIdWithDetails(parsedOrdonnanceId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Ordonnance not found with id: " + ordonnanceId));

        ordonnance.setStatus(StatutOrdonnance.PROCESSING);
        ordonnanceRepository.save(ordonnance);

        List<Medicament> candidates = medicationRepository.findAll()
                .stream()
                .limit(3)
                .toList();

        ordonnance.getMedicamentExtraits().clear();

        if (candidates.isEmpty()) {
            MedicamentExtrait extractedMedicament = new MedicamentExtrait();
            extractedMedicament.setDetectedName("Unknown medication");
            extractedMedicament.setDetectedDosage("N/A");
            extractedMedicament.setConfidence(0.50D);
            ordonnance.addMedicamentExtrait(extractedMedicament);
            ordonnance.setExtractedText("No medication catalog found; extraction placeholder generated.");
        } else {
            StringBuilder extractedText = new StringBuilder("Detected medications: ");

            for (Medicament candidate : candidates) {
                MedicamentExtrait extractedMedicament = new MedicamentExtrait();
                extractedMedicament.setMedicament(candidate);
                extractedMedicament.setDetectedName(candidate.getNomCommercial());
                extractedMedicament.setDetectedDosage(
                        candidate.getUniteDosage() == null || candidate.getUniteDosage().isBlank()
                                ? candidate.getDosage()
                                : candidate.getDosage() + " " + candidate.getUniteDosage()
                );
                extractedMedicament.setConfidence(0.85D);
                ordonnance.addMedicamentExtrait(extractedMedicament);

                extractedText.append(candidate.getNomCommercial()).append("; ");
            }

            ordonnance.setExtractedText(extractedText.toString());
        }

        ordonnance.setStatus(StatutOrdonnance.PROCESSED);
        Ordonnance savedOrdonnance = ordonnanceRepository.save(ordonnance);

        return ordonnanceMapper.toResponse(savedOrdonnance);
    }

// Resolves image URL from file storage or provided direct URL.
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

// Stores multipart file under storage and returns persisted file path.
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

// Extracts original file extension for storage naming.
    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return ".bin";
        }

        return filename.substring(filename.lastIndexOf('.'));
    }

// Parses numeric id values passed as path variables.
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
}


