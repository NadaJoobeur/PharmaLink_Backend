package pharmalink.app.features.medicaments.service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.model.UniteDosageMedicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.stocks.repository.StockRepository;
import pharmalink.app.features.medicaments.dto.RechercheMedicamentResponse;
import pharmalink.app.features.medicaments.mapper.MedicamentMapper;

@Service
@RequiredArgsConstructor
// Ce service retourne des cartes patient basees sur stock actif et matching deterministe.
public class RechercheMedicamentServiceImpl implements RechercheMedicamentService {

    private final MedicamentRepository medicationRepository;
    private final StockRepository stockRepository;
    private final MedicamentMapper medicationMapper;

    private record RankedMedication(Medicament medication, int score) {
    }

    @Override
    @Transactional(readOnly = true)
    // Cette methode cherche sur le catalogue actif puis classe les candidats par score deterministe.
    public List<RechercheMedicamentResponse> search(
            String query,
            FormeMedicament form,
            String dosageAmount,
            String dosageUnit
    ) {
        String normalizedQuery = normalizeToNull(query);
        String normalizedDosageAmount = normalizeToNull(dosageAmount);
        String normalizedDosageUnit = UniteDosageMedicament.normalizeNullable(dosageUnit);

        List<Medicament> catalogCandidates = medicationRepository.search(
                null,
                form,
                normalizedDosageAmount,
                normalizedDosageUnit
        );

        if (catalogCandidates.isEmpty()) {
            return List.of();
        }

        Set<Long> availableMedicationIds = stockRepository
                .findAvailableMedicationIdsInActivePharmacies(StatutPharmacie.ACTIVE);

        if (availableMedicationIds.isEmpty()) {
            return List.of();
        }

        List<RankedMedication> rankedMatches = catalogCandidates.stream()
                .filter(medication -> availableMedicationIds.contains(medication.getId()))
                .map(medication -> new RankedMedication(medication, scoreMedication(medication, normalizedQuery)))
                .filter(match -> match.score() > 0)
                .sorted(
                        Comparator.comparingInt(RankedMedication::score).reversed()
                                .thenComparing(match -> safeLower(match.medication().getNomCommercial()))
                                .thenComparing(match -> match.medication().getId())
                )
                .toList();

        if (rankedMatches.isEmpty()) {
            return List.of();
        }

        Map<String, List<RankedMedication>> grouped = rankedMatches.stream()
                .collect(Collectors.groupingBy(
                        match -> buildDeduplicationKey(match.medication()),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        return grouped.values().stream()
                .map(this::toSearchResponse)
                .toList();
    }

    // Cette methode transforme un groupe deduplique en une seule carte patient.
    private RechercheMedicamentResponse toSearchResponse(List<RankedMedication> group) {
        Medicament representative = group.get(0).medication();
        List<Long> allIds = group.stream()
                .map(match -> match.medication().getId())
                .distinct()
                .toList();

        return medicationMapper.toSearchResponse(representative, allIds);
    }

    // Cette methode calcule le meilleur score entre nom commercial et DCI.
    private int scoreMedication(Medicament medication, String normalizedQuery) {
        if (normalizedQuery == null) {
            return 1;
        }

        int nameScore = scoreField(normalizedQuery, medication.getNomCommercial());
        int dciScore = scoreField(normalizedQuery, medication.getDci());

        return Math.max(nameScore, dciScore);
    }

    // Cette methode attribue un score deterministe a un candidat texte.
    private int scoreField(String normalizedQuery, String candidateValue) {
        String normalizedCandidate = MedicationSearchTextNormalizer.normalize(candidateValue);

        if (normalizedCandidate.isEmpty()) {
            return 0;
        }

        String compactQuery = MedicationSearchTextNormalizer.compact(normalizedQuery);
        String compactCandidate = MedicationSearchTextNormalizer.compact(normalizedCandidate);

        if (normalizedCandidate.equals(normalizedQuery) || compactCandidate.equals(compactQuery)) {
            return 100;
        }

        if (normalizedCandidate.startsWith(normalizedQuery) || compactCandidate.startsWith(compactQuery)) {
            return 90;
        }

        if (normalizedCandidate.contains(normalizedQuery) || compactCandidate.contains(compactQuery)) {
            return 75;
        }

        if (matchesAnyTokenPrefix(normalizedQuery, normalizedCandidate)) {
            return 70;
        }

        if (compactQuery.length() < 4 || compactCandidate.length() < 4) {
            return 0;
        }

        int distance = levenshteinDistance(compactQuery, compactCandidate);
        int maxLength = Math.max(compactQuery.length(), compactCandidate.length());
        double similarity = 1D - ((double) distance / maxLength);

        if (distance <= 1) {
            return 60;
        }

        if (distance == 2 && similarity >= 0.72D) {
            return 55;
        }

        if (similarity >= 0.82D) {
            return 50;
        }

        return 0;
    }

    // Cette methode compare la requete aux tokens du candidat normalise.
    private boolean matchesAnyTokenPrefix(String normalizedQuery, String normalizedCandidate) {
        return MedicationSearchTextNormalizer.tokens(normalizedCandidate).stream()
                .anyMatch(token -> token.startsWith(normalizedQuery) || normalizedQuery.startsWith(token));
    }

    // Cette methode calcule la distance de Levenshtein sans dependance externe.
    private int levenshteinDistance(String left, String right) {
        int[][] dp = new int[left.length() + 1][right.length() + 1];

        for (int i = 0; i <= left.length(); i++) {
            dp[i][0] = i;
        }

        for (int j = 0; j <= right.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= left.length(); i++) {
            for (int j = 1; j <= right.length(); j++) {
                int cost = left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }

        return dp[left.length()][right.length()];
    }

    // Cette methode construit la cle metier d unicite d une carte medicament.
    private String buildDeduplicationKey(Medicament medication) {
        return String.join("|",
                safeLower(medication.getNomCommercial()),
                medication.getForme().name(),
                safeLower(medication.getDosage()),
                safeLower(medication.getUniteDosage())
        );
    }

    // Cette methode normalise les champs texte optionnels.
    private String normalizeToNull(String value) {
        if (value == null) {
            return null;
        }

        String normalized = MedicationSearchTextNormalizer.normalize(value);
        return normalized.isEmpty() ? null : normalized;
    }

    // Cette methode protege les comparaisons texte contre les nulls.
    private String safeLower(String value) {
        return value == null ? "" : value.toLowerCase();
    }
}
