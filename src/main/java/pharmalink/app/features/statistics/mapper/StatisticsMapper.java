package pharmalink.app.features.statistics.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.features.statistics.dto.BiTopMedicamentResponse;

@Component
// Transforme les projections brutes de la base en DTOs de réponse BI.
public class StatisticsMapper {

    // Convertit une ligne Object[] de la requête d'agrégation en DTO typé.
    public BiTopMedicamentResponse toTopMedicamentResponse(Object[] row) {
        String name         = (String) row[0];
        long demandCount    = ((Number) row[1]).longValue();
        long totalQuantity  = ((Number) row[2]).longValue();
        long retrievedCount = ((Number) row[3]).longValue();

        int fulfillmentRate = demandCount > 0
            ? (int) Math.round((retrievedCount * 100.0) / demandCount)
            : 0;

        return new BiTopMedicamentResponse(name, demandCount, totalQuantity, fulfillmentRate);
    }
}
