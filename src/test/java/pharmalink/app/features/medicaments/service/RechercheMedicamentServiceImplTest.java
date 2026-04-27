package pharmalink.app.features.medicaments.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;
import pharmalink.app.features.medicaments.mapper.MedicamentMapper;

@ExtendWith(MockitoExtension.class)
// Verifies patient medication search only returns references with real active stock.
class RechercheMedicamentServiceImplTest {

    @Mock
    private MedicamentRepository medicationRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private MedicamentMapper medicationMapper;

    @InjectMocks
    private RechercheMedicamentServiceImpl medicationSearchService;

    // Filters out medication references that are not available in any active pharmacy stock.
    @Test
    void searchReturnsOnlyMedicationsWithAvailableActiveStock() {
        Medicament availableMedication = buildMedication(1L, "Doliprane");
        Medicament unavailableMedication = buildMedication(2L, "Doliprane Generic");
        RechercheMedicamentResponse mappedResponse = RechercheMedicamentResponse.builder()
                .id(1L)
                .name("Doliprane")
                .build();

        when(medicationRepository.search("doli", null, null, "mg"))
                .thenReturn(List.of(availableMedication, unavailableMedication));
        when(stockRepository.findAvailableMedicationIdsInActivePharmacies(StatutPharmacie.ACTIVE))
                .thenReturn(Set.of(1L));
        when(medicationMapper.toSearchResponse(availableMedication)).thenReturn(mappedResponse);

        List<RechercheMedicamentResponse> result = medicationSearchService.search("doli", null, null, "mg");

        assertThat(result).containsExactly(mappedResponse);
        verify(medicationMapper).toSearchResponse(availableMedication);
        verify(medicationMapper, never()).toSearchResponse(unavailableMedication);
    }

    private Medicament buildMedication(Long id, String name) {
        Medicament medication = new Medicament();
        medication.setId(id);
        medication.setNomCommercial(name);
        medication.setForme(FormeMedicament.COMPRIME);
        return medication;
    }
}
