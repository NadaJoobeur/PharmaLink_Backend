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
import pharmalink.app.domain.medicaments.model.StockMedicamentPharmacie;
import pharmalink.app.domain.medicaments.repository.StockMedicamentPharmacieRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.features.recherchepharmacies.mapper.RecherchePharmaciesMapper;

@Service
@RequiredArgsConstructor
// Implements distance and availability search for pharmacies.
public class RecherchePharmaciesServiceImpl implements RecherchePharmaciesService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final PharmacieRepository pharmacieRepository;
    private final StockMedicamentPharmacieRepository stockRepository;
    private final RecherchePharmaciesMapper pharmacySearchMapper;

    @Override
    @Transactional(readOnly = true)
// Applies radius, open-only and medication availability filters.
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
                .filter(pharmacy -> !openOnly || Boolean.TRUE.equals(pharmacy.getEstOuvert()))
                .toList();

        if (filteredByOpen.isEmpty()) {
            return List.of();
        }

        Map<Long, List<StockMedicamentPharmacie>> stocksByPharmacy = loadStocksByPharmacy(filteredByOpen, requestedMedicamentIds);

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

            List<StockMedicamentPharmacie> stocks = stocksByPharmacy.getOrDefault(pharmacy.getId(), List.of());

            if (!requestedMedicamentIds.isEmpty() && !hasAllRequestedMedicament(stocks, requestedMedicamentIds)) {
                continue;
            }

            results.add(pharmacySearchMapper.toResponse(pharmacy, roundDistance(distanceKm), stocks));
        }

        return results;
    }

// Validates mandatory geographic coordinates from the query contract.
    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null) {
            throw new BadRequestException("patientLatitude is required");
        }
        if (longitude == null) {
            throw new BadRequestException("patientLongitude is required");
        }
    }

// Applies frontend radius defaults and allowed value range.
    private double normalizeRadius(Double radiusKm) {
        if (radiusKm == null) {
            return 5D;
        }

        if (radiusKm < 1D || radiusKm > 10D) {
            throw new BadRequestException("radiusKm must be between 1 and 10");
        }

        return radiusKm;
    }

// Parses medication identifier query values from repeated or comma-separated params.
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

// Loads medication stocks grouped by pharmacy to evaluate availability quickly.
    private Map<Long, List<StockMedicamentPharmacie>> loadStocksByPharmacy(
            List<Pharmacie> pharmacies,
            Set<Long> requestedMedicamentIds
    ) {
        List<Long> pharmacyIds = pharmacies.stream().map(Pharmacie::getId).toList();

        List<StockMedicamentPharmacie> stocks;
        if (requestedMedicamentIds.isEmpty()) {
            stocks = new ArrayList<>();
            for (Long pharmacyId : pharmacyIds) {
                stocks.addAll(stockRepository.findByPharmacieId(pharmacyId));
            }
        } else {
            stocks = stockRepository.findAvailableStocks(pharmacyIds, requestedMedicamentIds);
        }

        if (stocks.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Long, List<StockMedicamentPharmacie>> stocksByPharmacy = new HashMap<>();
        for (StockMedicamentPharmacie stock : stocks) {
            stocksByPharmacy
                    .computeIfAbsent(stock.getPharmacie().getId(), ignored -> new ArrayList<>())
                    .add(stock);
        }

        return stocksByPharmacy;
    }

// Verifies that all requested medication ids are available for one pharmacy.
    private boolean hasAllRequestedMedicament(List<StockMedicamentPharmacie> stocks, Set<Long> requestedMedicamentIds) {
        if (requestedMedicamentIds.isEmpty()) {
            return true;
        }

        Set<Long> availableMedicamentIds = stocks.stream()
                .filter(stock -> stock.getAvailableQuantity() != null && stock.getAvailableQuantity() > 0)
                .map(stock -> stock.getMedicament().getId())
                .collect(HashSet::new, HashSet::add, HashSet::addAll);

        return availableMedicamentIds.containsAll(requestedMedicamentIds);
    }

// Computes geographic distance between two coordinates in kilometers.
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

// Rounds distance to two decimals for frontend readability.
    private double roundDistance(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}


