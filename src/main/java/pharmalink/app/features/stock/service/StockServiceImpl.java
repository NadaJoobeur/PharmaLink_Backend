package pharmalink.app.features.stock.service;

import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.model.UniteDosageMedicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.approvisionnements.service.DemandeApprovisionnementService;
import pharmalink.app.features.notifications.service.NotificationPharmacieService;
import pharmalink.app.features.stock.dto.StockCreateRequest;
import pharmalink.app.features.stock.dto.StockResponse;
import pharmalink.app.features.stock.dto.StockUpdateRequest;
import pharmalink.app.features.stock.mapper.StockMapper;

@Service
@RequiredArgsConstructor
@Transactional
// Implements pharmacy stock management use cases.
public class StockServiceImpl implements StockService {

    private static final Set<TypeNotificationPharmacie> STOCK_NOTIFICATION_TYPES = Set.of(
            TypeNotificationPharmacie.STOCK_FAIBLE,
            TypeNotificationPharmacie.STOCK_RUPTURE
    );

    private final StockRepository stockRepository;
    private final MedicamentRepository medicamentRepository;
    private final PharmacieRepository pharmacieRepository;
    private final StockMapper stockMapper;
    private final NotificationPharmacieRepository notificationPharmacieRepository;
    private final NotificationPharmacieService notificationPharmacieService;
    private final DemandeApprovisionnementService demandeApprovisionnementService;

    @Override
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
        verifierEtNotifierStock(savedStock);
        synchroniserApprovisionnementsDisponibles(savedStock);

        return stockMapper.toResponse(savedStock);
    }

    @Override
    @Transactional(readOnly = true)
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
    public List<StockResponse> listerAlertesStock(Long pharmacieId) {
        return stockRepository.findAlertStocksByPharmacieIdWithMedicament(pharmacieId)
                .stream()
                .map(stockMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StockResponse getStock(Long pharmacieId, Long stockId) {
        Stock stock = findStockByIdAndPharmacieId(stockId, pharmacieId);
        return stockMapper.toResponse(stock);
    }

    @Override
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
        verifierEtNotifierStock(updatedStock);
        synchroniserApprovisionnementsDisponibles(updatedStock);

        return stockMapper.toResponse(updatedStock);
    }

    @Override
    public void supprimerStock(Long pharmacieId, Long stockId) {
        findStockByIdAndPharmacieId(stockId, pharmacieId);

        notificationPharmacieRepository.deleteByPharmacieIdAndReferenceIdAndTypeIn(
                pharmacieId,
                stockId,
                STOCK_NOTIFICATION_TYPES
        );

        int deletedRows = stockRepository.deleteOwnedStock(stockId, pharmacieId);
        if (deletedRows == 0) {
            return;
        }
    }

    private void verifierEtNotifierStock(Stock stock) {
        int quantite = stock.getQuantite();
        int seuil = stock.getSeuilAlerte();
        Medicament medicament = stock.getMedicament();
        String nom = medicament.getNomCommercial();
        String dci = medicament.getDci() != null ? medicament.getDci() : "-";
        String laboratoire = medicament.getLaboratoire() != null ? medicament.getLaboratoire() : "-";
        String forme = medicament.getForme() != null ? medicament.getForme().name() : "-";
        String dosage = construireDosage(medicament.getDosage(), medicament.getUniteDosage());
        String prix = stock.getPrixVente() != null ? stock.getPrixVente().toPlainString() : "-";
        Pharmacie pharmacie = stock.getPharmacie();

        String details = "Nom:" + nom
                + "|DCI:" + dci
                + "|Laboratoire:" + laboratoire
                + "|Forme:" + forme
                + "|Dosage:" + dosage
                + "|Prix:" + prix
                + "|Quantite:" + quantite
                + "|Seuil:" + seuil;

        if (quantite == 0) {
            notificationPharmacieService.creerNotification(
                    pharmacie,
                    TypeNotificationPharmacie.STOCK_RUPTURE,
                    "Rupture de stock",
                    "Le medicament " + nom
                            + " est en rupture de stock. Reapprovisionnez-le pour eviter les demandes non traitees.",
                    details,
                    stock.getId()
            );
            return;
        }

        if (quantite <= seuil) {
            notificationPharmacieService.creerNotification(
                    pharmacie,
                    TypeNotificationPharmacie.STOCK_FAIBLE,
                    "Stock faible",
                    "Le stock du medicament " + nom
                            + " est faible (" + quantite + " unite(s) restantes pour un seuil d'alerte de "
                            + seuil + "). Pensez a le reapprovisionner.",
                    details,
                    stock.getId()
            );
        }
    }

    private void synchroniserApprovisionnementsDisponibles(Stock stock) {
        if (stock.getQuantite() <= 0 || stock.getPharmacie() == null || stock.getMedicament() == null) {
            return;
        }

        demandeApprovisionnementService.synchroniserDemandesDisponiblesDepuisStock(
                stock.getPharmacie().getId(),
                stock.getMedicament()
        );
    }

    private String construireDosage(String dosage, String uniteDosage) {
        if (dosage == null || dosage.isBlank()) {
            return "-";
        }

        if (uniteDosage == null || uniteDosage.isBlank()) {
            return dosage.trim();
        }

        return dosage.trim() + " " + uniteDosage.trim();
    }

    private Pharmacie findPharmacieById(Long pharmacieId) {
        return pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable avec l id : " + pharmacieId
                ));
    }

    private Stock findStockByIdAndPharmacieId(Long stockId, Long pharmacieId) {
        return stockRepository.findByIdAndPharmacieIdWithMedicament(stockId, pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stock introuvable avec l id : " + stockId + " pour la pharmacie : " + pharmacieId
                ));
    }

    private Medicament findOrCreateMedicament(
            String nomCommercial,
            String dci,
            String dosage,
            String dosageUnit,
            FormeMedicament forme,
            String laboratoire
    ) {
        String normalizedDosageUnit = UniteDosageMedicament.normalize(dosageUnit);
        List<Medicament> matchingMedicaments = medicamentRepository.findExistingMedicaments(
                normalize(nomCommercial),
                normalize(dci),
                normalize(dosage),
                normalizedDosageUnit,
                forme,
                normalize(laboratoire)
        );

        if (!matchingMedicaments.isEmpty()) {
            return matchingMedicaments.get(0);
        }

        return createMedicament(
                normalize(nomCommercial),
                normalize(dci),
                normalize(dosage),
                normalizedDosageUnit,
                forme,
                normalize(laboratoire)
        );
    }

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

    private String normalize(String value) {
        return value == null ? null : value.trim();
    }
}