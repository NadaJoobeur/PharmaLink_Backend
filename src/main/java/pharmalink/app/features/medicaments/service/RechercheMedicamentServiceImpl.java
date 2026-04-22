package pharmalink.app.features.medicaments.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.medicaments.model.FormeGalenique;
import pharmalink.app.domain.medicaments.model.UniteDosageMedicament;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;
import pharmalink.app.features.medicaments.mapper.MedicamentMapper;

@Service
@RequiredArgsConstructor
// Implements shared medication search business logic.
public class RechercheMedicamentServiceImpl implements RechercheMedicamentService {

    private final MedicamentRepository medicationRepository;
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
        FormeGalenique normalizedForm = toFormeGalenique(form);

        return medicationRepository.search(
                        normalizedQuery,
                        normalizedForm,
                        normalizedDosageAmount,
                        normalizedDosageUnit
                )
                .stream()
                .map(medicationMapper::toSearchResponse)
                .toList();
    }

// Converts the frontend enum contract to the persisted medicament enum.
    private FormeGalenique toFormeGalenique(FormeMedicament form) {
        return form == null ? null : FormeGalenique.valueOf(form.name());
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


