package pharmalink.app.features.statistics.service;

import java.util.List;
import pharmalink.app.features.statistics.dto.BiPharmacyFunnelResponse;
import pharmalink.app.features.statistics.dto.BiReclamationOverviewResponse;
import pharmalink.app.features.statistics.dto.BiReservationFlowResponse;
import pharmalink.app.features.statistics.dto.BiTerritorialCoverageResponse;
import pharmalink.app.features.statistics.dto.BiTopMedicamentResponse;
import pharmalink.app.features.statistics.dto.BiUserActivityResponse;
import pharmalink.app.features.statistics.dto.BiHeaderKpisResponse;

// Expose les agregats BI calcules depuis les donnees réelles.
public interface StatisticsService {

    List<BiTopMedicamentResponse> getTopMedications(int limit);

    BiUserActivityResponse getUserActivity();

    BiTerritorialCoverageResponse getTerritorialCoverage();

    BiReclamationOverviewResponse getReclamationOverview();

    BiReservationFlowResponse getReservationFlow();

    BiPharmacyFunnelResponse getPharmacyFunnel();

    BiHeaderKpisResponse getHeaderKpis();

}
