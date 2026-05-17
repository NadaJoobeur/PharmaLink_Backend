package pharmalink.app.features.recherchepharmacies.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
import pharmalink.app.domain.systemRules.model.RegleSysteme;
import pharmalink.app.domain.systemRules.repository.RegleSystemeRepository;
import pharmalink.app.features.recherchepharmacies.dto.RecherchePharmaciesResponse;
import pharmalink.app.features.recherchepharmacies.mapper.RecherchePharmaciesMapper;
import pharmalink.app.shared.pharmacy.PharmacyOpeningStatusResolver;

@Service
@RequiredArgsConstructor
// Ce service recherche les pharmacies actives et n embarque les médicaments que si la recherche en depend.
public class RecherchePharmaciesServiceImpl implements RecherchePharmaciesService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double DEFAULT_MIN_RADIUS_KM = 1D;
    private static final double DEFAULT_MAX_RADIUS_KM = 50D;
    private static final double DEFAULT_RADIUS_KM = 5D;
    private static final int DEFAULT_RESULTS_LIMIT = 20;

    private final PharmacieRepository pharmacieRepository;
    private final StockRepository stockRepository;
    private final RegleSystemeRepository regleSystemeRepository;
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

        SearchRules searchRules = resolveSearchRules();
        double effectiveRadiusKm = normalizeRadius(radiusKm, searchRules);
        int resultsLimit = normalizeResultsLimit(searchRules.limiteResultatsPharmacies());
        boolean openOnly = Boolean.TRUE.equals(onlyOpen);
        Set<Long> requestedMedicamentIds = parseMedicamentIds(medicationIds);

        List<Pharmacie> basePharmacies = pharmacieRepository.findByStatut(StatutPharmacie.ACTIVE);
        if (basePharmacies.isEmpty()) {
            return List.of();
        }

        boolean withMedicationContext = !requestedMedicamentIds.isEmpty();
        Map<Long, List<Stock>> stocksByPharmacy = withMedicationContext
                ? loadStocksByPharmacy(basePharmacies)
                : Collections.emptyMap();

        List<SearchCandidate> candidates = new ArrayList<>();

        for (Pharmacie pharmacy : basePharmacies) {
            boolean openNow = pharmacyOpeningStatusResolver.isOpenNow(pharmacy.getHoraires());
            if (openOnly && !openNow) {
                continue;
            }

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
                candidates.add(new SearchCandidate(
                        pharmacy,
                        distanceKm,
                        openNow,
                        List.of(),
                        0
                ));
                continue;
            }

            List<Stock> stocks = stocksByPharmacy.getOrDefault(pharmacy.getId(), List.of());

            if (!hasAnyRequestedMedicament(stocks, requestedMedicamentIds)) {
                continue;
            }

            List<Stock> responseStocks = filterResponseStocks(stocks, requestedMedicamentIds);
            int availableCount = countAvailableRequestedMedicaments(responseStocks);

            candidates.add(new SearchCandidate(
                    pharmacy,
                    distanceKm,
                    openNow,
                    responseStocks,
                    availableCount
            ));
        }

        sortCandidates(candidates, withMedicationContext);

        return candidates.stream()
                .limit(resultsLimit)
                .map(candidate -> pharmacySearchMapper.toResponse(
                        candidate.pharmacy(),
                        roundDistance(candidate.distanceKm()),
                        candidate.responseStocks()
                ))
                .toList();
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

    // Cette methode charge les regles systeme courantes ou des valeurs par defaut.
    private SearchRules resolveSearchRules() {
        return regleSystemeRepository.findTopByOrderByDateMiseAJourDesc()
                .map(this::toSearchRules)
                .orElseGet(() -> new SearchRules(
                        DEFAULT_MIN_RADIUS_KM,
                        DEFAULT_MAX_RADIUS_KM,
                        DEFAULT_RESULTS_LIMIT
                ));
    }

    // Cette methode transforme l entite persistee en configuration exploitable.
    private SearchRules toSearchRules(RegleSysteme regleSysteme) {
        double minRadiusKm = regleSysteme.getMinRayonKm() == null
                ? DEFAULT_MIN_RADIUS_KM
                : regleSysteme.getMinRayonKm();

        double maxRadiusKm = regleSysteme.getMaxRayonKm() == null
                ? DEFAULT_MAX_RADIUS_KM
                : regleSysteme.getMaxRayonKm();

        if (minRadiusKm > maxRadiusKm) {
            minRadiusKm = DEFAULT_MIN_RADIUS_KM;
            maxRadiusKm = DEFAULT_MAX_RADIUS_KM;
        }

        int resultsLimit = regleSysteme.getLimiteResultatsPharmacies() == null
                ? DEFAULT_RESULTS_LIMIT
                : regleSysteme.getLimiteResultatsPharmacies();

        return new SearchRules(minRadiusKm, maxRadiusKm, resultsLimit);
    }

    // Cette methode borne le rayon de recherche a partir des regles systeme.
    private double normalizeRadius(Double radiusKm, SearchRules searchRules) {
        double minRadiusKm = searchRules.minRayonKm();
        double maxRadiusKm = searchRules.maxRayonKm();

        if (radiusKm == null) {
            return clamp(DEFAULT_RADIUS_KM, minRadiusKm, maxRadiusKm);
        }

        if (radiusKm < minRadiusKm || radiusKm > maxRadiusKm) {
            throw new BadRequestException(
                    "radiusKm must be between " + formatRadius(minRadiusKm) + " and " + formatRadius(maxRadiusKm)
            );
        }

        return radiusKm;
    }

    // Cette methode normalise la limite de resultats issue des regles systeme.
    private int normalizeResultsLimit(int configuredLimit) {
        return configuredLimit > 0 ? configuredLimit : DEFAULT_RESULTS_LIMIT;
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

    // Cette methode compte les médicaments demandes effectivement disponibles.
    private int countAvailableRequestedMedicaments(List<Stock> stocks) {
        return (int) stocks.stream()
                .filter(stock -> stock.getQuantite() != null && stock.getQuantite() > 0)
                .map(stock -> stock.getMedicament().getId())
                .distinct()
                .count();
    }

    // Cette methode trie les pharmacies avant d appliquer la limite de resultats.
    private void sortCandidates(List<SearchCandidate> candidates, boolean withMedicationContext) {
        Comparator<SearchCandidate> comparator = Comparator
                .comparing(SearchCandidate::openNow, Comparator.reverseOrder());

        if (withMedicationContext) {
            comparator = comparator.thenComparing(
                    Comparator.comparingInt(SearchCandidate::availableCount).reversed()
            );
        }

        comparator = comparator
                .thenComparingDouble(SearchCandidate::distanceKm)
                .thenComparing(candidate -> candidate.pharmacy().getNom(), String.CASE_INSENSITIVE_ORDER);

        candidates.sort(comparator);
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

    // Cette methode borne une valeur entre un min et un max.
    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    // Cette methode formate un rayon pour les messages d erreur.
    private String formatRadius(double value) {
        return value % 1 == 0 ? String.valueOf((int) value) : String.valueOf(value);
    }

    // Transporte les regles de recherche resolues.
    private record SearchRules(
            double minRayonKm,
            double maxRayonKm,
            int limiteResultatsPharmacies
    ) {
    }

    // Transporte une pharmacie candidate avant mapping final.
    private record SearchCandidate(
            Pharmacie pharmacy,
            double distanceKm,
            boolean openNow,
            List<Stock> responseStocks,
            int availableCount
    ) {
    }
}
