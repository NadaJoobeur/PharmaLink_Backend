package pharmalink.app.features.medicaments.service;

import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.medicaments.model.UniteDosageMedicament;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;
import pharmalink.app.features.medicaments.mapper.MedicamentMapper;

@Service
@RequiredArgsConstructor
// Implements shared medication search business logic.
public class RechercheMedicamentServiceImpl implements RechercheMedicamentService {

    private final MedicamentRepository medicationRepository;
    private final StockRepository stockRepository;
    private final MedicamentMapper medicationMapper;

    @Override
    @Transactional(readOnly = true)
// Searches medications while validating dosage unit contract.
    public List<RechercheMedicamentResponse> search(
            String query,
            FormeMedicament form,
            String dosageAmount,
            String dosageUnit
    ) {
        String normalizedQuery = normalizeToNull(query);
        String normalizedDosageAmount = normalizeToNull(dosageAmount);
        String normalizedDosageUnit = UniteDosageMedicament.normalize(dosageUnit);

        List<Medicament> matchingMedications = medicationRepository.search(
                normalizedQuery,
                form,
                normalizedDosageAmount,
                normalizedDosageUnit
        );

        if (matchingMedications.isEmpty()) {
            return List.of();
        }

        Set<Long> availableMedicationIds = stockRepository
                .findAvailableMedicationIdsInActivePharmacies(StatutPharmacie.ACTIVE);

        return matchingMedications.stream()
                .filter(medication -> availableMedicationIds.contains(medication.getId()))
                .map(medicationMapper::toSearchResponse)
                .toList();

    }



// Converts blank values to null for optional repository filters.
    private String normalizeToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}


