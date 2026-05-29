package pharmalink.app.features.stock.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.notifications.service.NotificationPharmacieService;
import pharmalink.app.features.stock.dto.StockCreateRequest;
import pharmalink.app.features.stock.dto.StockResponse;
import pharmalink.app.features.stock.mapper.StockMapper;

@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

    @Mock
    private StockRepository stockRepository;

    @Mock
    private MedicamentRepository medicamentRepository;

    @Mock
    private PharmacieRepository pharmacieRepository;

    @Mock
    private StockMapper stockMapper;

    @Mock
    private NotificationPharmacieRepository notificationPharmacieRepository;

    @Mock
    private NotificationPharmacieService notificationPharmacieService;

    @InjectMocks
    private StockServiceImpl stockService;

    @Test
    void addStockReusesFirstMatchingMedicationWhenLegacyDuplicatesExist() {
        Pharmacie pharmacie = new Pharmacie();
        pharmacie.setId(28L);

        Medicament duplicate1 = buildMedication(46L);
        Medicament duplicate2 = buildMedication(214L);

        StockCreateRequest request = new StockCreateRequest(
                "doliprane",
                "Paracetamol",
                "1000",
                "mg",
                FormeMedicament.COMPRIME,
                "SANOFI",
                15,
                BigDecimal.valueOf(4.900),
                3
        );

        when(pharmacieRepository.findById(28L)).thenReturn(java.util.Optional.of(pharmacie));
        when(medicamentRepository.findExistingMedicaments(
                "doliprane",
                "Paracetamol",
                "1000",
                "mg",
                FormeMedicament.COMPRIME,
                "SANOFI"
        )).thenReturn(List.of(duplicate1, duplicate2));
        when(stockRepository.existsByPharmacieIdAndMedicamentId(28L, 46L)).thenReturn(false);
        when(stockRepository.save(any(Stock.class))).thenAnswer(invocation -> {
            Stock stock = invocation.getArgument(0);
            stock.setId(501L);
            stock.setDateMaj(LocalDateTime.now());
            return stock;
        });
        when(stockMapper.toResponse(any(Stock.class))).thenReturn(new StockResponse(
                501L,
                28L,
                46L,
                "doliprane",
                "Paracetamol",
                "1000",
                "mg",
                FormeMedicament.COMPRIME,
                "SANOFI",
                15,
                BigDecimal.valueOf(4.900),
                3,
                LocalDateTime.now()
        ));

        StockResponse response = stockService.ajouterStock(28L, request);

        ArgumentCaptor<Stock> stockCaptor = ArgumentCaptor.forClass(Stock.class);
        verify(stockRepository).save(stockCaptor.capture());
        verify(medicamentRepository, never()).save(any(Medicament.class));

        Stock savedStock = stockCaptor.getValue();
        assertThat(savedStock.getMedicament().getId()).isEqualTo(46L);
        assertThat(savedStock.getPharmacie().getId()).isEqualTo(28L);
        assertThat(response.medicamentId()).isEqualTo(46L);
    }

    private Medicament buildMedication(Long id) {
        Medicament medicament = new Medicament();
        medicament.setId(id);
        medicament.setNomCommercial("doliprane");
        medicament.setDci("Paracetamol");
        medicament.setDosage("1000");
        medicament.setUniteDosage("mg");
        medicament.setForme(FormeMedicament.COMPRIME);
        medicament.setLaboratoire("SANOFI");
        return medicament;
    }
}
