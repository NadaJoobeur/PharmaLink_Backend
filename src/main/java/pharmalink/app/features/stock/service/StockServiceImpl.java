package pharmalink.app.features.stock.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.model.UniteDosageMedicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.stock.dto.StockCreateRequest;
import pharmalink.app.features.stock.dto.StockResponse;
import pharmalink.app.features.stock.dto.StockUpdateRequest;
import pharmalink.app.features.stock.mapper.StockMapper;

// Implementation des cas d usage metier de gestion des stocks.
@Service
@RequiredArgsConstructor
@Transactional
public class StockServiceImpl implements StockService {

    private final StockRepository stockRepository;
    private final MedicamentRepository medicamentRepository;
    private final PharmacieRepository pharmacieRepository;
    private final StockMapper stockMapper;

    @Override
    // Ajoute un stock apres resolution de la pharmacie et du medicament cible.
    public StockResponse ajouterStock(Long pharmacieId, StockCreateRequest request) {
        Pharmacie pharmacie = findPharmacieById(pharmacieId);
        Medicament medicament = findOrCreateMedicament(
                request.nomCommercial(),
                request.dci(),
                request.dosage(),
                request.dosageUnit(),
                request.forme(),
                request.laboratoire()
        );

        if (stockRepository.existsByPharmacieIdAndMedicamentId(pharmacieId, medicament.getId())) {
            throw new ConflictException("Ce medicament est deja dans votre stock");
        }

        Stock stock = new Stock();
        stock.setPharmacie(pharmacie);
        stock.setMedicament(medicament);
        stock.setQuantite(request.quantite());
        stock.setPrixVente(request.prixVente());
        stock.setSeuilAlerte(request.seuilAlerte());

        Stock savedStock = stockRepository.save(stock);
        return stockMapper.toResponse(savedStock);
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne la liste des stocks d une pharmacie avec ou sans filtre de recherche.
    public List<StockResponse> listerStocks(Long pharmacieId, String search) {
        List<Stock> stocks = (search == null || search.isBlank())
                ? stockRepository.findByPharmacieIdWithMedicament(pharmacieId)
                : stockRepository.searchByPharmacie(pharmacieId, search.trim());

        return stocks.stream()
                .map(stockMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne uniquement les stocks en alerte d une pharmacie pour le dashboard.
    public List<StockResponse> listerAlertesStock(Long pharmacieId) {
        return stockRepository.findAlertStocksByPharmacieIdWithMedicament(pharmacieId)
                .stream()
                .map(stockMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    // Retourne un stock unique apres verification de son appartenance a la pharmacie.
    public StockResponse getStock(Long pharmacieId, Long stockId) {
        Stock stock = findStockByIdAndPharmacieId(stockId, pharmacieId);
        return stockMapper.toResponse(stock);
    }

    @Override
    // Met a jour completement un stock en le rattachant au bon medicament si besoin.
    public StockResponse modifierStock(Long pharmacieId, Long stockId, StockUpdateRequest request) {
        Stock stock = findStockByIdAndPharmacieId(stockId, pharmacieId);
        Medicament medicament = findOrCreateMedicament(
                request.nomCommercial(),
                request.dci(),
                request.dosage(),
                request.dosageUnit(),
                request.forme(),
                request.laboratoire()
        );

        stockRepository.findByPharmacieIdAndMedicamentId(pharmacieId, medicament.getId())
                .filter(existingStock -> !existingStock.getId().equals(stockId))
                .ifPresent(existingStock -> {
                    throw new ConflictException("Ce medicament est deja dans votre stock");
                });

        stock.setMedicament(medicament);
        stock.setQuantite(request.quantite());
        stock.setPrixVente(request.prixVente());
        stock.setSeuilAlerte(request.seuilAlerte());

        Stock updatedStock = stockRepository.save(stock);
        return stockMapper.toResponse(updatedStock);
    }

    @Override
    // Supprime un stock apres verification de son appartenance a la pharmacie.
    public void supprimerStock(Long pharmacieId, Long stockId) {
        Stock stock = findStockByIdAndPharmacieId(stockId, pharmacieId);
        stockRepository.delete(stock);
    }

    // Charge une pharmacie existante a partir de son identifiant.
    private Pharmacie findPharmacieById(Long pharmacieId) {
        return pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable avec l id : " + pharmacieId
                ));
    }

    // Charge un stock precis avec son medicament en controlant la pharmacie proprietaire.
    private Stock findStockByIdAndPharmacieId(Long stockId, Long pharmacieId) {
        return stockRepository.findByIdAndPharmacieIdWithMedicament(stockId, pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stock introuvable avec l id : " + stockId + " pour la pharmacie : " + pharmacieId
                ));
    }

    // Retourne un medicament existant ou cree une nouvelle reference si elle n existe pas.
    private Medicament findOrCreateMedicament(
            String nomCommercial,
            String dci,
            String dosage,
            String dosageUnit,
            FormeMedicament forme,
            String laboratoire
    ) {
        String normalizedDosageUnit = UniteDosageMedicament.normalize(dosageUnit);

        return medicamentRepository.findExistingMedicament(
                normalize(nomCommercial),
                normalize(dci),
                normalize(dosage),
                normalizedDosageUnit,
                forme,
                normalize(laboratoire)
        ).orElseGet(() -> createMedicament(
                normalize(nomCommercial),
                normalize(dci),
                normalize(dosage),
                normalizedDosageUnit,
                forme,
                normalize(laboratoire)
        ));
    }

    // Cree et persiste une nouvelle reference medicament dans le referentiel.
    private Medicament createMedicament(
            String nomCommercial,
            String dci,
            String dosage,
            String dosageUnit,
            FormeMedicament forme,
            String laboratoire
    ) {
        Medicament medicament = new Medicament();
        medicament.setNomCommercial(nomCommercial);
        medicament.setDci(dci);
        medicament.setDosage(dosage);
        medicament.setUniteDosage(dosageUnit);
        medicament.setForme(forme);
        medicament.setLaboratoire(laboratoire);
        return medicamentRepository.save(medicament);
    }

    // Nettoie les valeurs textuelles avant comparaison ou persistance.
    private String normalize(String value) {
        return value == null ? null : value.trim();
    }
}
