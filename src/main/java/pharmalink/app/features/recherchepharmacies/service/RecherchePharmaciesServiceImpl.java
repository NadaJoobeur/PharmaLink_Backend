package pharmalink.app.features.recherchepharmacies.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.features.recherchepharmacies.mapper.RecherchePharmaciesMapper;
import pharmalink.app.shared.pharmacy.PharmacyOpeningStatusResolver;

@Service
@RequiredArgsConstructor
// Ce service recherche les pharmacies actives et n embarque les medicaments que si la recherche en depend.
public class RecherchePharmaciesServiceImpl implements RecherchePharmaciesService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final PharmacieRepository pharmacieRepository;
    private final StockRepository stockRepository;
    private final RecherchePharmaciesMapper pharmacySearchMapper;
    private final PharmacyOpeningStatusResolver pharmacyOpeningStatusResolver;

    @Override
    @Transactional(readOnly = true)
    // Cette methode filtre les pharmacies par distance et ne charge les stocks que si un medicament est cible.
    public List<RecherchePharmaciesResponse> search(
            Double radiusKm,
            Boolean onlyOpen,
            List<String> medicationIds,
            Double patientLatitude,
            Double patientLongitude
    ) {
        validateCoordinates(patientLatitude, patientLongitude);

        double effectiveRadiusKm = normalizeRadius(radiusKm);
        boolean openOnly = Boolean.TRUE.equals(onlyOpen);
        Set<Long> requestedMedicamentIds = parseMedicamentIds(medicationIds);

        List<Pharmacie> basePharmacies = pharmacieRepository.findByStatut(StatutPharmacie.ACTIVE);

        List<Pharmacie> filteredByOpen = basePharmacies.stream()
                .filter(pharmacy -> !openOnly || pharmacyOpeningStatusResolver.isOpenNow(pharmacy.getHoraires()))
                .toList();

        if (filteredByOpen.isEmpty()) {
            return List.of();
        }

        boolean withMedicationContext = !requestedMedicamentIds.isEmpty();

        Map<Long, List<Stock>> stocksByPharmacy = withMedicationContext
                ? loadStocksByPharmacy(filteredByOpen)
                : Collections.emptyMap();

        List<RecherchePharmaciesResponse> results = new ArrayList<>();

        for (Pharmacie pharmacy : filteredByOpen) {
            double distanceKm = haversineDistanceKm(
                    patientLatitude,
                    patientLongitude,
                    pharmacy.getLatitude(),
                    pharmacy.getLongitude()
            );

            if (distanceKm > effectiveRadiusKm) {
                continue;
            }

            if (!withMedicationContext) {
                results.add(pharmacySearchMapper.toResponse(pharmacy, roundDistance(distanceKm), List.of()));
                continue;
            }

            List<Stock> stocks = stocksByPharmacy.getOrDefault(pharmacy.getId(), List.of());

            if (!hasAnyRequestedMedicament(stocks, requestedMedicamentIds)) {
                continue;
            }

            List<Stock> responseStocks = filterResponseStocks(stocks, requestedMedicamentIds);

            results.add(pharmacySearchMapper.toResponse(pharmacy, roundDistance(distanceKm), responseStocks));
        }

        return results;
    }

    // Cette methode valide la presence des coordonnees patient.
    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null) {
            throw new BadRequestException("patientLatitude is required");
        }
        if (longitude == null) {
            throw new BadRequestException("patientLongitude is required");
        }
    }

    // Cette methode borne le rayon de recherche.
    private double normalizeRadius(Double radiusKm) {
        if (radiusKm == null) {
            return 5D;
        }

        if (radiusKm < 1D || radiusKm > 10D) {
            throw new BadRequestException("radiusKm must be between 1 and 10");
        }

        return radiusKm;
    }

    // Cette methode convertit les medicationIds recus depuis la requete.
    private Set<Long> parseMedicamentIds(List<String> medicationIds) {
        if (medicationIds == null || medicationIds.isEmpty()) {
            return Set.of();
        }

        Set<Long> parsedIds = new HashSet<>();

        for (String rawValue : medicationIds) {
            if (rawValue == null || rawValue.isBlank()) {
                continue;
            }

            String[] tokens = rawValue.split(",");
            for (String token : tokens) {
                String trimmed = token.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                try {
                    parsedIds.add(Long.valueOf(trimmed));
                } catch (NumberFormatException exception) {
                    throw new BadRequestException("medicationIds must contain numeric values");
                }
            }
        }

        return parsedIds;
    }

    // Cette methode charge les stocks des pharmacies avec le detail medicament.
    private Map<Long, List<Stock>> loadStocksByPharmacy(List<Pharmacie> pharmacies) {
        List<Long> pharmacyIds = pharmacies.stream()
                .map(Pharmacie::getId)
                .toList();

        List<Stock> stocks = new ArrayList<>();

        for (Long pharmacyId : pharmacyIds) {
            stocks.addAll(stockRepository.findByPharmacieIdWithMedicament(pharmacyId));
        }

        if (stocks.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Long, List<Stock>> stocksByPharmacy = new HashMap<>();

        for (Stock stock : stocks) {
            stocksByPharmacy
                    .computeIfAbsent(stock.getPharmacie().getId(), ignored -> new ArrayList<>())
                    .add(stock);
        }

        return stocksByPharmacy;
    }

    // Cette methode verifie qu au moins un medicament demande est disponible dans la pharmacie.
    private boolean hasAnyRequestedMedicament(List<Stock> stocks, Set<Long> requestedMedicamentIds) {
        return stocks.stream()
                .filter(stock -> stock.getQuantite() != null && stock.getQuantite() > 0)
                .map(stock -> stock.getMedicament().getId())
                .anyMatch(requestedMedicamentIds::contains);
    }

    // Cette methode limite la reponse aux seuls medicaments lies a la recherche.
    private List<Stock> filterResponseStocks(List<Stock> stocks, Set<Long> requestedMedicamentIds) {
        return stocks.stream()
                .filter(stock -> requestedMedicamentIds.contains(stock.getMedicament().getId()))
                .toList();
    }

    // Cette methode calcule la distance entre le patient et la pharmacie.
    private double haversineDistanceKm(
            double lat1,
            double lon1,
            double lat2,
            double lon2
    ) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(dLon / 2), 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    // Cette methode arrondit la distance pour l affichage.
    private double roundDistance(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
