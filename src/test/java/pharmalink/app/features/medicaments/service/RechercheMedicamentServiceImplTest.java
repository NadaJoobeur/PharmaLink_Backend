package pharmalink.app.features.medicaments.service;

import static org.assertj.core.api.Assertions.assertThat;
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
// Ce test verifie que la recherche patient n expose que des medicaments avec stock actif.
class RechercheMedicamentServiceImplTest {

    @Mock
    private MedicamentRepository medicationRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private MedicamentMapper medicationMapper;

    @InjectMocks
    private RechercheMedicamentServiceImpl medicationSearchService;

    // Ce test verifie qu une carte sans stock actif n est pas retournee.
    @Test
    void searchReturnsOnlyMedicationsAvailableInActivePharmacies() {
        Medicament doliprane = buildMedication(1L, "Doliprane", "Paracetamol", "1000", "mg");
        Medicament generic = buildMedication(2L, "Paracetamol Generic", "Paracetamol", "500", "mg");

        RechercheMedicamentResponse responseDoliprane = RechercheMedicamentResponse.builder()
                .id(1L)
                .name("Doliprane")
                .allIds(List.of(1L))
                .build();

        when(medicationRepository.search("paracetamol", null, null, "mg"))
                .thenReturn(List.of(doliprane, generic));
        when(stockRepository.findAvailableMedicationIdsInActivePharmacies(StatutPharmacie.ACTIVE))
                .thenReturn(Set.of(1L));
        when(medicationMapper.toSearchResponse(doliprane, List.of(1L)))
                .thenReturn(responseDoliprane);

        List<RechercheMedicamentResponse> result =
                medicationSearchService.search("paracetamol", null, null, "mg");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Doliprane");
        verify(medicationMapper).toSearchResponse(doliprane, List.of(1L));
    }

    // Ce test verifie que les doublons disponibles produisent une seule carte.
    @Test
    void searchDeduplicatesAvailableEquivalentEntries() {
        Medicament duplicate1 = buildMedication(21L, "Doliprane", "Paracetamol", "1000", "mg");
        Medicament duplicate2 = buildMedication(29L, "Doliprane", "Paracetamol", "1000", "mg");

        RechercheMedicamentResponse mappedResponse = RechercheMedicamentResponse.builder()
                .id(21L)
                .name("Doliprane")
                .allIds(List.of(21L, 29L))
                .build();

        when(medicationRepository.search("paracetamol", null, null, "mg"))
                .thenReturn(List.of(duplicate1, duplicate2));
        when(stockRepository.findAvailableMedicationIdsInActivePharmacies(StatutPharmacie.ACTIVE))
                .thenReturn(Set.of(21L, 29L));
        when(medicationMapper.toSearchResponse(duplicate1, List.of(21L, 29L)))
                .thenReturn(mappedResponse);

        List<RechercheMedicamentResponse> result =
                medicationSearchService.search("paracetamol", null, null, "mg");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAllIds()).containsExactlyInAnyOrder(21L, 29L);
    }

    private Medicament buildMedication(
            Long id,
            String name,
            String dci,
            String dosage,
            String uniteDosage
    ) {
        Medicament medication = new Medicament();
        medication.setId(id);
        medication.setNomCommercial(name);
        medication.setDci(dci);
        medication.setForme(FormeMedicament.COMPRIME);
        medication.setDosage(dosage);
        medication.setUniteDosage(uniteDosage);
        return medication;
    }
}
