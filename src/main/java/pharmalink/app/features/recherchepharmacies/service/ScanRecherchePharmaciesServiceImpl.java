package pharmalink.app.features.recherchepharmacies.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;
import pharmalink.app.features.medicaments.service.RechercheMedicamentService;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.features.recherchepharmacies.dto.ScanRecherchePharmaciesRequest;

@Service
@RequiredArgsConstructor
// Ce service isole la recherche pharmacies issue du scan OCR.
public class ScanRecherchePharmaciesServiceImpl implements ScanRecherchePharmaciesService {

    private final RecherchePharmaciesService recherchePharmaciesService;
    private final RechercheMedicamentService rechercheMedicamentService;

    @Override
    @Transactional(readOnly = true)
    // Cette methode convertit des libelles scannes en IDs avant la recherche pharmacies.
    public List<RecherchePharmaciesResponse> searchFromScan(ScanRecherchePharmaciesRequest request) {
        if (request == null) {
            throw new BadRequestException("request body is required");
        }

        Set<Long> resolvedMedicationIds = resolveMedicationIds(request.getMedicationLabels());
        if (resolvedMedicationIds.isEmpty()) {
            return List.of();
        }

        List<String> medicationIds = resolvedMedicationIds.stream()
                .map(String::valueOf)
                .toList();

        return recherchePharmaciesService.search(
                request.getRadiusKm(),
                request.getOnlyOpen(),
                medicationIds,
                request.getPatientLatitude(),
                request.getPatientLongitude()
        );
    }

    // Cette methode resout les libelles valides du patient vers le catalogue.
    private Set<Long> resolveMedicationIds(List<String> medicationLabels) {
        if (medicationLabels == null || medicationLabels.isEmpty()) {
            return Set.of();
        }

        Set<Long> resolvedIds = new LinkedHashSet<>();

        for (String rawLabel : medicationLabels) {
            String labelForSearch = normalizeMedicationLabel(rawLabel);
            if (labelForSearch == null) {
                continue;
            }

            List<RechercheMedicamentResponse> matches = rechercheMedicamentService.search(
                    labelForSearch,
                    null,
                    null,
                    null
            );

            if (matches.isEmpty()) {
                continue;
            }

            RechercheMedicamentResponse bestMatch = matches.get(0);

            if (bestMatch.getAllIds() != null && !bestMatch.getAllIds().isEmpty()) {
                resolvedIds.addAll(bestMatch.getAllIds());
                continue;
            }

            if (bestMatch.getId() != null) {
                resolvedIds.add(bestMatch.getId());
            }
        }

        return resolvedIds;
    }

    // Cette methode retire le dosage final pour mieux rechercher le nom.
    private String normalizeMedicationLabel(String rawLabel) {
        if (rawLabel == null) {
            return null;
        }

        String trimmed = rawLabel.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        String withoutCommaTail = trimmed.split(",")[0].trim();
        String withoutTrailingDosage = withoutCommaTail
                .replaceAll("(?i)\\s+\\d+(?:[.,]\\d+)*(?:\\s*/\\s*\\d+(?:[.,]\\d+)*)?\\s*(mg|g|ml|mcg|ug|ui|u\\.i\\.|mui|mu|mmol|meq|l|cl|%)\\b.*$", "")
                .trim();

        if (!withoutTrailingDosage.isEmpty()) {
            return withoutTrailingDosage;
        }

        return withoutCommaTail.isEmpty() ? trimmed : withoutCommaTail;
    }
}